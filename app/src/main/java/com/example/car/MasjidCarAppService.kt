package com.example.car

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarLocation
import androidx.car.app.model.Distance
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Metadata
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Place
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.PlaceMarker
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.data.BookmarksAndMasjidExtrasRepository
import com.example.data.LocationProvider
import com.example.data.MasjidRepository
import com.example.data.UserPreferencesRepository
import com.example.domain.IslamicCalendar
import com.example.domain.LatLngPoint
import com.example.domain.Masjid
import com.example.domain.PrayerName
import com.example.domain.PrayerTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android Auto Car App Library service (POI category) providing nearby masjids on a map,
 * live prayer & Jumu'ah times, and 1-tap navigation handoff to the vehicle head unit.
 */
class MasjidCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator {
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return if (isDebuggable) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session = MasjidCarSession()
}

private class MasjidCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return CarMasjidHomeScreen(carContext)
    }
}

private class CarMasjidHomeScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locationProvider = LocationProvider(carContext)
    private val masjidRepository = MasjidRepository(carContext)
    private val prefs = UserPreferencesRepository(carContext)
    private val extrasRepo = BookmarksAndMasjidExtrasRepository.getInstance(carContext)

    private var isLoading = true
    private var masjids: List<Masjid> = emptyList()
    private var anchorPoint: LatLngPoint = LatLngPoint(21.4225, 39.8262)
    private var headerTitle: String = "Nearby Masjids"
    private var hasLocationPermission = false

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                scope.cancel()
            }
        })
        loadMasjids()
    }

    private fun loadMasjids() {
        isLoading = true
        invalidate()
        scope.launch {
            val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
            val method = settings?.calculationMethod ?: com.example.domain.CalculationMethod.ISNA
            val madhab = settings?.asrMadhab ?: com.example.domain.AsrMadhab.STANDARD
            hasLocationPermission = ContextCompat.checkSelfPermission(
                carContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    carContext,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            val liveLoc = if (hasLocationPermission) {
                withContext(Dispatchers.IO) { locationProvider.getCurrentOrLastLocation() }
            } else {
                null
            }
            val center = liveLoc ?: settings?.lastLocation ?: anchorPoint
            anchorPoint = center

            val schedule = PrayerTimeCalculator.calculateSchedule(
                latitude = center.latitude,
                longitude = center.longitude,
                method = method,
                madhab = madhab
            )
            val jumuah = IslamicCalendar.resolveJumuahWindowStatus(
                todayMaghribMillis = schedule.entries.firstOrNull { it.name == PrayerName.MAGHRIB }?.timeMillis,
                todayAsrMillis = schedule.entries.firstOrNull { it.name == PrayerName.ASR }?.timeMillis
            )
            headerTitle = if (jumuah.isActive) {
                "Jumu'ah · Nearby Masjids"
            } else {
                val next = schedule.nextPrayer
                if (next != null) {
                    "Next: ${next.name.displayName} ${next.formattedTime}"
                } else {
                    "Nearby Masjids"
                }
            }

            // Show cached offline masjids immediately while attempting live fetch
            val cached = withContext(Dispatchers.IO) {
                masjidRepository.loadOfflineMasjidsNow(
                    center = center,
                    referenceForDistance = center,
                    method = method,
                    madhab = madhab
                )
            }
            if (cached.isNotEmpty()) {
                masjids = prioritizePinnedHomeMasjid(cached)
                isLoading = false
                invalidate()
            }

            val live = runCatching {
                masjidRepository.fetchNearbyMasjids(
                    center = center,
                    referenceForDistance = center,
                    method = method,
                    madhab = madhab,
                    radiusMeters = 12_000.0
                ).masjids
            }.getOrNull()

            if (!live.isNullOrEmpty()) {
                masjids = prioritizePinnedHomeMasjid(live)
            }
            isLoading = false
            invalidate()
        }
    }

    private fun prioritizePinnedHomeMasjid(list: List<Masjid>): List<Masjid> {
        val homeId = extrasRepo.homeMasjid.value?.id ?: return list
        val pinned = list.firstOrNull { it.id == homeId } ?: return list
        return listOf(pinned) + list.filterNot { it.id == homeId }
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Prayer Times")
                    .setOnClickListener {
                        screenManager.push(CarPrayerTimesScreen(carContext, anchorPoint))
                    }
                    .build()
            )
            .build()

        val builder = PlaceListMapTemplate.Builder()
            .setTitle(headerTitle)
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .setCurrentLocationEnabled(hasLocationPermission)
            .setOnContentRefreshListener { loadMasjids() }

        if (isLoading && masjids.isEmpty()) {
            return builder.setLoading(true).build()
        }

        val homeId = extrasRepo.homeMasjid.value?.id
        val itemListBuilder = ItemList.Builder()
            .setNoItemsMessage("No masjids cached nearby yet. Open Masjid Map on your phone or tap Refresh.")

        // Car App Library POI lists cap at 6 rows while driving
        masjids.take(6).forEach { masjid ->
            val distanceKm = (masjid.distanceMeters / 1000.0).coerceAtLeast(0.1)
            val distSpan = DistanceSpan.create(
                Distance.create(distanceKm, Distance.UNIT_KILOMETERS)
            )
            val prefix = if (masjid.id == homeId) "Home · " else ""
            val rowTitle = "$prefix${masjid.name}"
            val subtitle = android.text.SpannableString("  · ${masjid.address}").apply {
                setSpan(distSpan, 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val place = Place.Builder(
                CarLocation.create(masjid.location.latitude, masjid.location.longitude)
            )
                .setMarker(
                    PlaceMarker.Builder()
                        .setColor(if (masjid.id == homeId) CarColor.PRIMARY else CarColor.SECONDARY)
                        .build()
                )
                .build()

            itemListBuilder.addItem(
                Row.Builder()
                    .setTitle(rowTitle)
                    .addText(subtitle)
                    .setBrowsable(true)
                    .setMetadata(Metadata.Builder().setPlace(place).build())
                    .setOnClickListener {
                        screenManager.push(CarMasjidDetailScreen(carContext, masjid))
                    }
                    .build()
            )
        }

        val firstAnchor = masjids.firstOrNull()?.location ?: anchorPoint
        builder.setAnchor(
            Place.Builder(CarLocation.create(firstAnchor.latitude, firstAnchor.longitude)).build()
        )

        return builder
            .setLoading(false)
            .setItemList(itemListBuilder.build())
            .build()
    }
}

private class CarMasjidDetailScreen(
    carContext: CarContext,
    private val masjid: Masjid
) : Screen(carContext) {

    private val extrasRepo = BookmarksAndMasjidExtrasRepository.getInstance(carContext)

    override fun onGetTemplate(): Template {
        val nextPrayer = masjid.prayerSchedule.nextPrayer
        val iqamah = extrasRepo.iqamahByMasjid.value[masjid.id].orEmpty()
        val jumuah = extrasRepo.jumuahByMasjid.value[masjid.id]
        val isJumuah = IslamicCalendar.resolveJumuahWindowStatus().isActive

        val paneBuilder = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle(masjid.address)
                    .addText(
                        nextPrayer?.let {
                            val iqamahText = iqamah[it.name]?.let { iq -> " · Iqamah $iq" }.orEmpty()
                            "Next: ${it.name.displayName} ${it.formattedTime}$iqamahText"
                        } ?: "Local prayer schedule ready"
                    )
                    .build()
            )

        if (jumuah?.isConfigured == true) {
            paneBuilder.addRow(
                Row.Builder()
                    .setTitle(if (isJumuah) "Today's Jumu'ah" else "Jumu'ah Khutbah")
                    .addText(jumuah.summaryText())
                    .build()
            )
        }

        val navigateAction = Action.Builder()
            .setTitle("Navigate")
            .setFlags(Action.FLAG_PRIMARY)
            .setOnClickListener {
                val navUri = "geo:${masjid.location.latitude},${masjid.location.longitude}?q=${Uri.encode(masjid.name)}".toUri()
                val navIntent = Intent(CarContext.ACTION_NAVIGATE, navUri)
                runCatching {
                    carContext.startCarApp(navIntent)
                }.onFailure {
                    CarToast.makeText(
                        carContext,
                        "No navigation app available on car screen.",
                        CarToast.LENGTH_SHORT
                    ).show()
                }
            }
            .build()

        val timesAction = Action.Builder()
            .setTitle("All Times")
            .setOnClickListener {
                screenManager.push(CarPrayerTimesScreen(carContext, masjid.location, masjid.name))
            }
            .build()

        paneBuilder.addAction(navigateAction)
        paneBuilder.addAction(timesAction)

        return PaneTemplate.Builder(paneBuilder.build())
            .setTitle(masjid.name)
            .setHeaderAction(Action.BACK)
            .build()
    }
}

private class CarPrayerTimesScreen(
    carContext: CarContext,
    private val location: LatLngPoint,
    private val titleOverride: String? = null
) : Screen(carContext) {

    private val prefs = UserPreferencesRepository(carContext)
    private val extrasRepo = BookmarksAndMasjidExtrasRepository.getInstance(carContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rowsData: List<Pair<String, String>> = emptyList()
    private var headerTitle: String = titleOverride ?: "Today's Prayer Times"

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                scope.cancel()
            }
        })
        loadSchedule()
    }

    private fun loadSchedule() {
        scope.launch {
            val settings = runCatching { prefs.settingsFlow.first() }.getOrNull()
            val method = settings?.calculationMethod ?: com.example.domain.CalculationMethod.ISNA
            val madhab = settings?.asrMadhab ?: com.example.domain.AsrMadhab.STANDARD
            val schedule = PrayerTimeCalculator.calculateSchedule(
                latitude = location.latitude,
                longitude = location.longitude,
                method = method,
                madhab = madhab
            )
            val jumuah = IslamicCalendar.resolveJumuahWindowStatus(
                todayMaghribMillis = schedule.entries.firstOrNull { it.name == PrayerName.MAGHRIB }?.timeMillis,
                todayAsrMillis = schedule.entries.firstOrNull { it.name == PrayerName.ASR }?.timeMillis
            )
            val homeMasjid = extrasRepo.homeMasjid.value
            val homeJumuah = homeMasjid?.let { extrasRepo.jumuahByMasjid.value[it.id] }
            val hijri = IslamicCalendar.todayHijri()
            headerTitle = titleOverride ?: if (jumuah.isActive) {
                "Jumu'ah · ${hijri.formatted}"
            } else {
                hijri.formatted
            }

            rowsData = buildList {
                schedule.entries.forEach { entry ->
                    val marker = if (entry.isNext) " · Next" else ""
                    val subtitle = if (entry.name == PrayerName.DHUHR && jumuah.isActive && homeJumuah?.isConfigured == true) {
                        "Adhan ${entry.formattedTime} · Jumu'ah ${homeJumuah.summaryText()}"
                    } else {
                        "${entry.formattedTime}$marker"
                    }
                    add(entry.name.displayName to subtitle)
                }
            }
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
        rowsData.take(6).forEach { (name, detail) ->
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(name)
                    .addText(detail)
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(headerTitle)
            .setHeaderAction(Action.BACK)
            .setSingleList(listBuilder.build())
            .setLoading(rowsData.isEmpty())
            .build()
    }
}
