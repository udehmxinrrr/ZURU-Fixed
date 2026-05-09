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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.udeh.zuru.R
import com.udeh.zuru.navigation.*
import com.udeh.zuru.ui.theme.zurublue
import com.udeh.zuru.ui.viewmodel.UserViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ── Data ──────────────────────────────────────────────────────────────────────

data class QuickAction(val label: String, val icon: ImageVector, val route: String)
data class PopularDestination(val imageRes: Int, val name: String, val location: String)
data class NewsItem(
    val tag: String,
    val tagColor: Color,
    val headline: String,
    val summary: String,
    val timeAgo: String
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

val newsItems = listOf(
    NewsItem(
        tag = "New Attraction",
        tagColor = Color(0xFF4CAF50),
        headline = "Ol Pejeta Opens New Night Safari Experience",
        summary = "Kenya's largest black rhino sanctuary now offers guided night game drives with thermal imaging.",
        timeAgo = "2h ago"
    ),
    NewsItem(
        tag = "New Hotel",
        tagColor = Color(0xFF2196F3),
        headline = "Radisson Blu Opens Doors in Nairobi CBD",
        summary = "The 5-star property features 300 rooms, a rooftop pool and panoramic views of the Nairobi skyline.",
        timeAgo = "5h ago"
    ),
    NewsItem(
        tag = "Offer",
        tagColor = Color(0xFFFF9800),
        headline = "Sarova Hotels: 30% Off Beach Packages This December",
        summary = "Book any Sarova Whitesands or Salt Lick Safari package before November 30th and save big.",
        timeAgo = "1d ago"
    ),
    NewsItem(
        tag = "Upcoming",
        tagColor = Color(0xFF9C27B0),
        headline = "Lamu Cultural Festival Returns February 2026",
        summary = "The iconic dhow races, Swahili cuisine and live taarab music are back for a week-long celebration.",
        timeAgo = "2d ago"
    ),
    NewsItem(
        tag = "Offer",
        tagColor = Color(0xFFFF9800),
        headline = "Maasai Mara Lodges Slash Prices for Green Season",
        summary = "Several top lodges including Angama and &Beyond are offering up to 40% discounts during low season.",
        timeAgo = "3d ago"
    ),
    NewsItem(
        tag = "New Attraction",
        tagColor = Color(0xFF4CAF50),
        headline = "Karura Forest Adds New Cycling Trails",
        summary = "Nairobi's urban forest has expanded its network with 8km of new dedicated mountain biking paths.",
        timeAgo = "4d ago"
    ),
)

// ── Shared Drawer Content ─────────────────────────────────────────────────────
// A single composable used by every screen so the drawer is always consistent.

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
            // ── Receipts (new) ────────────────────────────────────────────────
            DrawerItem(
                icon = Icons.Default.Done,           // receipt-style checkmark icon
                label = "Receipts",
                selected = currentRoute == ROUT_RECEIPTS,
                onClick = { navigate(ROUT_RECEIPTS) }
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

// ── Drawer item helper ────────────────────────────────────────────────────────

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

// ── Quick Action Button ────────────────────────────────────────────────────────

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

// ── Popular Destination Card ───────────────────────────────────────────────────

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

// ── News Card ─────────────────────────────────────────────────────────────────

@Composable
fun NewsCard(item: NewsItem) {
    Card(
        modifier = Modifier.width(280.dp).height(150.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(item.tagColor.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(item.tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = item.tagColor)
                }
                Text(item.timeAgo, fontSize = 10.sp, color = Color.Gray)
            }
            Text(item.headline, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(item.summary, fontSize = 11.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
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
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(zurublue.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Star, null, tint = zurublue)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Trending Now 🔥", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("Naivasha trips are popular this weekend. Don't miss out!", fontSize = 12.sp, color = zurublue)
            }
        }
    }
}

// ── Home Screen ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    userViewModel: UserViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { featuredImages.size })

    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            val nextPage = (pagerState.currentPage + 1) % featuredImages.size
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
            LazyColumn(
                modifier = Modifier.padding(paddingValues).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(text = "Hello, ${user.username.ifBlank { "Traveller" }} 👋", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Where would you like to go today?", fontSize = 14.sp, color = Color.Gray)
                    }
                }

                item { SmartRecommendationCard() }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search destinations...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = zurublue) },
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = zurublue),
                        singleLine = true
                    )
                }

                item {
                    Text("Featured", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(10.dp))
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) { page ->
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        val alpha = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painterResource(featuredImages[page]),
                                null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(featuredImages.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (isSelected) 10.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) zurublue else Color.LightGray)
                            )
                        }
                    }
                }

                item {
                    Text("Popular Destinations", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(12.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(popularDestinations) { PopularCard(it) }
                    }
                }

                item {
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
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(newsItems) { NewsCard(it) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen(rememberNavController())
}