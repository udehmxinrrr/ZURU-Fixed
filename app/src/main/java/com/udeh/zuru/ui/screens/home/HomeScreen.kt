package com.udeh.zuru.ui.screens.home

import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.udeh.zuru.BuildConfig
import com.udeh.zuru.R
import com.udeh.zuru.navigation.*
import com.udeh.zuru.ui.theme.zurublue
import com.udeh.zuru.ui.viewmodel.UserViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import coil.compose.AsyncImage
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

// ── UI Data ───────────────────────────────────────────────────────────────────

data class QuickAction(val label: String, val icon: ImageVector, val route: String)
data class PopularDestination(val imageRes: Int, val name: String, val location: String)
data class NewsItem(
    val tag: String,
    val tagColor: Color,
    val headline: String,
    val summary: String,
    val timeAgo: String,
    val imageUrl: String? = null
)

val featuredImages = listOf(
    R.drawable.waterfall,
    R.drawable.mountkenya,
    R.drawable.kenyanbeach,
    R.drawable.maasaimara,
)

val popularDestinations = listOf(
    PopularDestination(R.drawable.lakevasha, "Lake Naivasha", "Nairobi, Kenya"),
    PopularDestination(R.drawable.hab, "Habari Lodge", "Mombasa, Kenya"),
    PopularDestination(R.drawable.lakenaivasha, "Lake Naivasha", "Naivasha, Kenya"),
    PopularDestination(R.drawable.savannah, "The Savannah", "Maasai Mara, Kenya"),
)

// ══════════════════════════════════════════════════════════════════════════════
// Travel News: API models, network client, repository, view model
// ══════════════════════════════════════════════════════════════════════════════

// ── Wikipedia Geosearch response models ─────────────────────────────────────
// https://www.mediawiki.org/wiki/API:Geosearch

private data class WikiGeoResponse(val query: WikiQuery?)
private data class WikiQuery(val pages: List<WikiPage> = emptyList())
private data class WikiPage(
    val pageid: Int,
    val title: String?,
    val thumbnail: WikiThumbnail?
)
private data class WikiThumbnail(val source: String?)

// ── Retrofit interface ───────────────────────────────────────────────────────

private interface WikipediaApi {
    @GET("w/api.php")
    suspend fun geosearch(
        @Query("ggscoord") coord: String,
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "geosearch",
        @Query("ggsradius") radius: Int = 20000,
        @Query("ggslimit") limit: Int = 5,
        @Query("prop") prop: String = "pageimages",
        @Query("piprop") piprop: String = "thumbnail",
        @Query("pithumbsize") thumbSize: Int = 500,
        @Query("format") format: String = "json",
        @Query("formatversion") formatVersion: Int = 2
    ): WikiGeoResponse
}

// ── Network client ───────────────────────────────────────────────────────────

private object WikipediaClient {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                // Wikimedia's API etiquette asks for an identifying User-Agent on all requests
                val request = chain.request().newBuilder()
                    .header("User-Agent", "ZuruApp/1.0 (com.udeh.zuru)")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val api: WikipediaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://en.wikipedia.org/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WikipediaApi::class.java)
    }
}

// ── NewsData.io response models ─────────────────────────────────────────────
// https://newsdata.io/documentation

private data class NewsDataResponse(
    val status: String,
    val totalResults: Int = 0,
    val results: List<NewsDataArticle> = emptyList()
)

private data class NewsDataArticle(
    val article_id: String?,
    val title: String?,
    val description: String?,
    val link: String?,
    val image_url: String?,
    val category: List<String> = emptyList(),
    val pubDate: String? // e.g. "2026-07-17 09:30:00" (UTC, no offset)
)

// ── Retrofit interface ───────────────────────────────────────────────────────

private interface NewsDataApi {
    @GET("api/1/latest")
    suspend fun getNews(
        @Query("apikey") apiKey: String,
        @Query("q") query: String = "tourism",
        @Query("country") country: String = "ke",
        @Query("language") language: String = "en"
    ): NewsDataResponse
}

// ── Network client ───────────────────────────────────────────────────────────

private object NewsDataApiClient {
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val api: NewsDataApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://newsdata.io/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NewsDataApi::class.java)
    }
}

// ── Repository: fetch + map into NewsItem ────────────────────────────────────

class NewsRepository(private val apiKey: String) {

    suspend fun fetchTravelNews(): List<NewsItem> {
        val response = NewsDataApiClient.api.getNews(apiKey = apiKey)
        return response.results
            .filter { !it.title.isNullOrBlank() }
            .map { it.toNewsItem() }
    }

    private fun NewsDataArticle.toNewsItem(): NewsItem {
        val (tag, color) = classify(title.orEmpty(), description.orEmpty(), category)
        return NewsItem(
            tag = tag,
            tagColor = color,
            headline = title.orEmpty(),
            summary = description?.take(140).orEmpty(),
            timeAgo = pubDate?.let { timeAgoFrom(it) } ?: "recently",
            imageUrl = image_url?.takeIf { it.isNotBlank() }
        )
    }

    private fun classify(title: String, description: String, categories: List<String>): Pair<String, Color> {
        val text = "$title $description".lowercase()
        return when {
            listOf("% off", "discount", "deal", "offer", "package").any { it in text } ->
                "Offer" to Color(0xFFFF9800)
            listOf("opens", "new hotel", "resort", "lodge").any { it in text } ->
                "New Hotel" to Color(0xFF2196F3)
            listOf("festival", "event", "returns", "upcoming", "season").any { it in text } ->
                "Upcoming" to Color(0xFF9C27B0)
            listOf("new attraction", "opens", "launch", "unveils").any { it in text } ->
                "New Attraction" to Color(0xFF4CAF50)
            categories.contains("tourism") -> "Upcoming" to Color(0xFF9C27B0)
            else -> "News" to Color(0xFF607D8B)
        }
    }

    /**
     * NewsData.io timestamps look like "2026-07-17 09:30:00" -- UTC with no offset,
     * so we parse as a LocalDateTime and attach the UTC zone ourselves.
     */
    private val publishedFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    private fun timeAgoFrom(timestamp: String): String {
        return try {
            val published = LocalDateTime.parse(timestamp, publishedFormatter).atZone(ZoneOffset.UTC)
            val minutes = ChronoUnit.MINUTES.between(published, ZonedDateTime.now(ZoneOffset.UTC))
            when {
                minutes < 60 -> "${minutes}m ago"
                minutes < 1440 -> "${minutes / 60}h ago"
                else -> "${minutes / 1440}d ago"
            }
        } catch (_: Exception) {
            "recently"
        }
    }
}

// ── ViewModel ─────────────────────────────────────────────────────────────────

sealed class NewsUiState {
    data object Loading : NewsUiState()
    data class Success(val items: List<NewsItem>) : NewsUiState()
    data class Error(val message: String) : NewsUiState()
}

class NewsViewModel(
    private val repository: NewsRepository = NewsRepository(apiKey = BuildConfig.NEWSDATA_API_KEY)
) : ViewModel() {

    private val _uiState = MutableStateFlow<NewsUiState>(NewsUiState.Loading)
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    init {
        loadNews()
    }

    fun loadNews() {
        viewModelScope.launch {
            _uiState.value = NewsUiState.Loading
            _uiState.value = try {
                NewsUiState.Success(repository.fetchTravelNews())
            } catch (e: Exception) {
                NewsUiState.Error(e.message ?: "Couldn't load travel news")
            }
        }
    }
}
data class FeaturedDestination(
    val name: String,
    val location: String,
    val imageUrl: String?,
    val fallbackImageRes: Int
)

private data class Anchor(val label: String, val lat: Double, val lon: Double, val fallbackImageRes: Int)

private val kenyaAnchors = listOf(
    Anchor("Nairobi", -1.286389, 36.817223, R.drawable.savannah),
    Anchor("Maasai Mara", -1.4061, 35.0117, R.drawable.maasaimara),
    Anchor("Diani Beach", -4.3167, 39.5833, R.drawable.kenyanbeach),
    Anchor("Lake Naivasha", -0.7167, 36.4333, R.drawable.lakenaivasha),
    Anchor("Mount Kenya", -0.1521, 37.3084, R.drawable.mountkenya),
    Anchor("Amboseli", -2.6527, 37.2606, R.drawable.waterfall),
)

class FeaturedRepository {

    suspend fun fetchDailyFeatured(): List<FeaturedDestination> = coroutineScope {
        kenyaAnchors.map { anchor ->
            async { fetchOne(anchor) }
        }.awaitAll()
    }

    private suspend fun fetchOne(anchor: Anchor): FeaturedDestination {
        return try {
            val response = WikipediaClient.api.geosearch(coord = "${anchor.lat}|${anchor.lon}")
            val pages = response.query?.pages.orEmpty()
            val page = pages.firstOrNull { it.thumbnail?.source != null } ?: pages.firstOrNull()
            ?: return fallback(anchor)

            FeaturedDestination(
                name = page.title?.takeIf { it.isNotBlank() } ?: anchor.label,
                location = "Kenya",
                imageUrl = page.thumbnail?.source,
                fallbackImageRes = anchor.fallbackImageRes
            )
        } catch (_: Exception) {
            fallback(anchor)
        }
    }

    private fun fallback(anchor: Anchor) = FeaturedDestination(
        name = anchor.label,
        location = "Kenya",
        imageUrl = null,
        fallbackImageRes = anchor.fallbackImageRes
    )
}
sealed class FeaturedUiState {
    data object Loading : FeaturedUiState()
    data class Success(val items: List<FeaturedDestination>) : FeaturedUiState()
    data class Error(val message: String) : FeaturedUiState()
}

class FeaturedViewModel(
    private val repository: FeaturedRepository = FeaturedRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow<FeaturedUiState>(FeaturedUiState.Loading)
    val uiState: StateFlow<FeaturedUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = FeaturedUiState.Loading
            _uiState.value = try {
                FeaturedUiState.Success(repository.fetchDailyFeatured())
            } catch (e: Exception) {
                FeaturedUiState.Error(e.message ?: "Couldn't load featured destinations")
            }
        }
    }
}
// ══════════════════════════════════════════════════════════════════════════════
// Shared Drawer Content
// ══════════════════════════════════════════════════════════════════════════════

@Composable
fun ZuruDrawerContent(
    navController: NavController,
    drawerState: DrawerState,
    currentRoute: String = ""
) {
    val scope = rememberCoroutineScope()

    fun navigate(route: String) {
        scope.launch { drawerState.close() }
        navController.navigate(route)
    }

    ModalDrawerSheet {
        // ── Logo block ────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(zurublue.copy(alpha = 0.07f))
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Zuru",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = zurublue
            )
            Text(
                text = "Explore Kenya",
                fontSize = 12.sp,
                color = zurublue.copy(alpha = 0.6f)
            )
        }

        HorizontalDivider()

        // ── Scrollable nav items ──────────────────────────────────────────────
        Column(
            modifier = Modifier
                .weight(1f)                         // takes all space between logo and logout
                .padding(vertical = 8.dp)
        ) {
            DrawerItem(
                icon = Icons.Default.Home,
                label = "Home",
                selected = currentRoute == ROUT_HOME,
                onClick = { navigate(ROUT_HOME) }
            )
            DrawerItem(
                icon = Icons.Default.Person,
                label = "Profile",
                selected = currentRoute == ROUT_PROFILE,
                onClick = { navigate(ROUT_PROFILE) }
            )
            DrawerItem(
                icon = Icons.Default.Home,
                label = "Hotels",
                selected = currentRoute == ROUT_HOTELS,
                onClick = { navigate(ROUT_HOTELS) }
            )
            DrawerItem(
                icon = Icons.Default.Star,
                label = "Tour with Zuru",
                selected = currentRoute == ROUT_TOURWITHZURU,
                onClick = { navigate(ROUT_TOURWITHZURU) }
            )
            DrawerItem(
                icon = Icons.Default.LocationOn,
                label = "Maps",
                selected = currentRoute == ROUT_MAPS,
                onClick = { navigate(ROUT_MAPS) }
            )
            DrawerItem(
                icon = Icons.Default.Person,
                label = "Tourers",
                selected = currentRoute == ROUT_TOURERS,
                onClick = { navigate(ROUT_TOURERS) }
            )
            DrawerItem(
                icon = Icons.Default.Search,
                label = "Discover",
                selected = currentRoute == ROUT_DISCOVER,
                onClick = { navigate(ROUT_DISCOVER) }
            )
            // ── Bookings ─────────────────────────────────────────────────────
            DrawerItem(
                icon = Icons.Default.Done,
                label = "Bookings",
                selected = currentRoute == ROUT_BOOKINGS,
                onClick = { navigate(ROUT_BOOKINGS) }
            )
            DrawerItem(
                icon = Icons.Default.CalendarMonth,
                label = "Booked Trips",
                selected = currentRoute == ROUT_BOOKEDTRIPS,
                onClick = { navigate(ROUT_BOOKEDTRIPS) }
            )
        }

        // ── Logout pinned to bottom ───────────────────────────────────────────
        HorizontalDivider()
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Close, contentDescription = null, tint = Color.Red) },
            label = { Text("Logout", color = Color.Red, fontWeight = FontWeight.SemiBold) },
            selected = false,
            onClick = { navigate(ROUT_LOGIN) },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null, tint = zurublue) },
        label = { Text(label, color = zurublue) },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = zurublue.copy(alpha = 0.1f),
            unselectedContainerColor = Color.Transparent
        ),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
    )
}

// ══════════════════════════════════════════════════════════════════════════════
// Reusable cards
// ══════════════════════════════════════════════════════════════════════════════

@Composable
fun QuickActionButton(action: QuickAction, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(zurublue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                tint = zurublue,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = action.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.DarkGray
        )
    }
}

@Composable
fun PopularCard(destination: PopularDestination) {
    Card(
        modifier = Modifier.width(160.dp).height(200.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = destination.imageRes),
                contentDescription = destination.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
            )
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                Text(destination.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(destination.location, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun NewsCard(item: NewsItem) {
    Card(
        modifier = Modifier.fillMaxWidth().height(180.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
            ) {
                if (item.imageUrl != null) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.headline,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = null,
                        tint = zurublue.copy(alpha = 0.4f),
                        modifier = Modifier.size(32.dp).align(Alignment.Center)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(item.tagColor.copy(alpha = 0.9f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(item.tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(item.headline, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(item.summary, fontSize = 11.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
                }
                Text(item.timeAgo, fontSize = 10.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
fun SmartRecommendationCard() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
    }
}

@Composable
private fun TravelNewsSection(newsViewModel: NewsViewModel) {
    val uiState by newsViewModel.uiState.collectAsState()
    val isRefreshing = uiState is NewsUiState.Loading

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Travel News", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Notifications, null, tint = zurublue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Live", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = zurublue)
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = { newsViewModel.loadNews() },
                enabled = !isRefreshing,
                modifier = Modifier.size(28.dp)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(color = zurublue, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh news", tint = zurublue, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    when (val state = uiState) {
        is NewsUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = zurublue)
            }
        }
        is NewsUiState.Error -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text("Couldn't load travel news right now.", fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { newsViewModel.loadNews() }) {
                    Text("Retry", color = zurublue)
                }
            }
        }
        is NewsUiState.Success -> {
            if (state.items.isEmpty()) {
                Text(
                    "No travel news right now — check back soon.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.items.forEach { NewsCard(it) }
                }
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Home Screen
// ══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    userViewModel: UserViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val newsViewModel: NewsViewModel = viewModel()
    val newsUiState by newsViewModel.uiState.collectAsState()
    val isRefreshing = newsUiState is NewsUiState.Loading
    val pullRefreshState = rememberPullToRefreshState()

    val featuredViewModel: FeaturedViewModel = viewModel()
    val featuredUiState by featuredViewModel.uiState.collectAsState()
    val featuredDestinations = (featuredUiState as? FeaturedUiState.Success)?.items.orEmpty()
    val pagerState = rememberPagerState(pageCount = { featuredDestinations.size.coerceAtLeast(1) })

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()


    LaunchedEffect(featuredDestinations) {
        if (featuredDestinations.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(4000)
            val nextPage = (pagerState.currentPage + 1) % featuredDestinations.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 1200, easing = EaseInOutCubic)
            )
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_HOME
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Zuru",
                            color = zurublue,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.MoreVert, "Menu", tint = zurublue, modifier = Modifier.padding(end = 10.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            }
        ) { paddingValues ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { newsViewModel.loadNews() },
                state = pullRefreshState,
                modifier = Modifier.padding(paddingValues).fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "Hello, ${user.username.ifBlank { "Traveller" }} 👋",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Where would you like to go today?",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    item { SmartRecommendationCard() }

                    item {
                        Text(
                            "Featured",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        if (featuredDestinations.isNotEmpty()) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            ) { page ->
                                val destination = featuredDestinations[page]
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = destination.imageUrl
                                            ?: destination.fallbackImageRes,
                                        contentDescription = destination.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                            .graphicsLayer {
                                                val pageOffset =
                                                    ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                                                alpha = 1f - pageOffset.coerceIn(0f, 1f)
                                            }
                                    )
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.6f)
                                                )
                                            )
                                        )
                                    )
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart)
                                            .padding(16.dp)
                                    ) {
                                        Text(
                                            destination.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                destination.location,
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Popular Destinations",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(popularDestinations) { PopularCard(it) }
                        }
                    }
                    item { TravelNewsSection(newsViewModel = newsViewModel) }
                }
        }   }

    }

}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen(rememberNavController())
}