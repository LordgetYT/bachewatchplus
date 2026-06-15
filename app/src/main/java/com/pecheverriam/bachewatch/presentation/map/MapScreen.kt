package com.pecheverriam.bachewatch.presentation.map

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.domain.model.PotholeReport
import com.pecheverriam.bachewatch.ui.theme.MoradoClaro
import com.pecheverriam.bachewatch.ui.theme.MoradoPrimario
import com.pecheverriam.bachewatch.ui.theme.AmarilloAcento
import com.pecheverriam.bachewatch.ui.theme.TextoOscuro
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    onCreateReportClick: (LatLng) -> Unit,
    modifier: Modifier = Modifier
) {
    val reports by viewModel.cachedReports.collectAsState()
    val networkState by viewModel.networkState.collectAsState()

    var selectedReport by remember { mutableStateOf<PotholeReport?>(null) }
    var showImagePreview by remember { mutableStateOf(false) }
    var showDescriptionDetail by remember { mutableStateOf(false) }
    
    val CDMX = LatLng(19.4326, -99.1332)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(CDMX, 14f)
    }

    var searchQuery by remember { mutableStateOf("") }
    val isSearching by viewModel.isSearching.collectAsState()
    val scope = rememberCoroutineScope()

    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    location?.let {
                        val userLatLng = LatLng(it.latitude, it.longitude)
                        cameraPositionState.position = CameraPosition.fromLatLngZoom(userLatLng, 15f)
                        viewModel.fetchReports(it.latitude, it.longitude)
                    }
                }
            } catch (e: SecurityException) {
                // Handle permission exception gracefully
            }
        }
    }

    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val target = cameraPositionState.position.target
            viewModel.fetchReports(target.latitude, target.longitude)
        }
    }

    Scaffold(
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FloatingActionButton(
                    onClick = {
                        val target = cameraPositionState.position.target
                        viewModel.fetchReports(target.latitude, target.longitude)
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MoradoPrimario,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar mapa")
                }

                FloatingActionButton(
                    onClick = { onCreateReportClick(cameraPositionState.position.target) },
                    containerColor = MoradoPrimario,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(bottom = if (selectedReport != null) 280.dp else 0.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Reportar bache")
                }
            }
        }
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission)
            ) {
                reports.forEach { report ->
                    val pos = LatLng(report.latitude, report.longitude)
                    Marker(
                        state = rememberMarkerState(position = pos),
                        title = "Bache: ${report.severity}",
                        snippet = report.description,
                        onClick = {
                            selectedReport = report
                            true
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Buscar zona o dirección...") },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextoOscuro,
                            unfocusedTextColor = TextoOscuro,
                            focusedPlaceholderColor = Color.Gray,
                            unfocusedPlaceholderColor = Color.Gray
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MoradoPrimario
                            )
                        },
                        trailingIcon = {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MoradoPrimario
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = Color.Gray
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (searchQuery.isNotBlank()) {
                                                viewModel.searchLocation(
                                                    query = searchQuery,
                                                    onResult = { targetLatLng ->
                                                        scope.launch {
                                                            cameraPositionState.animate(
                                                                CameraUpdateFactory.newLatLngZoom(targetLatLng, 15f)
                                                            )
                                                        }
                                                    },
                                                    onError = {
                                                        Toast.makeText(
                                                            context,
                                                            "No se pudo localizar la dirección. Verifica tu conexión.",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                )
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "Ir",
                                            color = MoradoPrimario,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = networkState is NetworkResult.Loading || networkState is NetworkResult.Error,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    when (networkState) {
                        is NetworkResult.Loading -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MoradoClaro.copy(alpha = 0.9f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Buscando baches...",
                                    color = MoradoPrimario,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        is NetworkResult.Error -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Error de red. Cargando caché offline.",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedReport != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                selectedReport?.let { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val severityColor = when (report.severity.uppercase()) {
                                        "HIGH" -> Color.Red
                                        "MEDIUM" -> AmarilloAcento
                                        else -> Color.Gray
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(severityColor.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = report.severity,
                                            color = if (report.severity.uppercase() == "MEDIUM") MoradoPrimario else severityColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (report.isSynced) Color.Green.copy(alpha = 0.15f)
                                                else AmarilloAcento.copy(alpha = 0.15f)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (report.isSynced) "Sincronizado" else "Pendiente",
                                            color = if (report.isSynced) Color(0xFF2E7D32) else MoradoPrimario,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "Cerrar",
                                    color = MoradoPrimario,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.clickable { selectedReport = null }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val imageSource = if (report.imageUrl.isNotEmpty()) report.imageUrl else report.localImagePath
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.LightGray)
                                        .clickable { showImagePreview = true }
                                ) {
                                    AsyncImage(
                                        model = imageSource,
                                        contentDescription = "Evidencia del bache",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showDescriptionDetail = true }
                                ) {
                                    Text(
                                        text = report.description.ifBlank { "Sin descripción detallada." },
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Coordenadas: ${String.format("%.4f", report.latitude)}, ${String.format("%.4f", report.longitude)}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                    
                                    Text(
                                        text = "Geohash: ${report.geohash}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }

                            // Horizontal Divider Line
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 12.dp)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            )

                            // Voting Panel ("¿Sigue allí?")
                            val sharedPrefs = remember(context) { 
                                context.getSharedPreferences("bachewatch_votes_prefs", Context.MODE_PRIVATE) 
                            }
                            val todayDate = remember { 
                                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()) 
                            }
                            val voteKey = "vote_${report.id}_$todayDate"
                            
                            var localVotedType by remember(report.id) { 
                                mutableStateOf(sharedPrefs.getString(voteKey, null)) 
                            }
                            var addedStillThereCount by remember(report.id) { mutableStateOf(0) }
                            var addedNotThereCount by remember(report.id) { mutableStateOf(0) }
                            
                            val totalStillThere = report.votesStillThere + addedStillThereCount
                            val totalNotThere = report.votesNotThere + addedNotThereCount

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "¿Sigue allí este bache?",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val hasVoted = localVotedType != null
                                    
                                    // Button Still There (Si)
                                    val isStillThereChosen = localVotedType == "STILL_THERE"
                                    Button(
                                        onClick = {
                                            if (localVotedType == null) {
                                                sharedPrefs.edit().putString(voteKey, "STILL_THERE").apply()
                                                localVotedType = "STILL_THERE"
                                                addedStillThereCount = 1
                                                viewModel.voteReport(report.id, true)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isStillThereChosen) Color(0xFF2E7D32)
                                                             else if (hasVoted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                                             else Color(0xFF4CAF50).copy(alpha = 0.12f),
                                            contentColor = if (isStillThereChosen) Color.White
                                                           else if (hasVoted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                                           else Color(0xFF2E7D32)
                                        ),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Sí ($totalStillThere)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }

                                    // Button Not There (No)
                                    val isNotThereChosen = localVotedType == "NOT_THERE"
                                    Button(
                                        onClick = {
                                            if (localVotedType == null) {
                                                sharedPrefs.edit().putString(voteKey, "NOT_THERE").apply()
                                                localVotedType = "NOT_THERE"
                                                addedNotThereCount = 1
                                                viewModel.voteReport(report.id, false)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isNotThereChosen) Color(0xFFC62828)
                                                             else if (hasVoted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                                             else Color(0xFFEF5350).copy(alpha = 0.12f),
                                            contentColor = if (isNotThereChosen) Color.White
                                                           else if (hasVoted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                                           else Color(0xFFC62828)
                                        ),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "No ($totalNotThere)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }

                                if (localVotedType != null) {
                                    val voteMsg = if (localVotedType == "STILL_THERE") "Votaste: Sigue allí" else "Votaste: Ya no está / Reparado"
                                    Text(
                                        text = "$voteMsg. Puedes volver a votar mañana.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }
                            }
                        }
                    }

                    // Description Dialog
                    if (showDescriptionDetail) {
                        AlertDialog(
                            onDismissRequest = { showDescriptionDetail = false },
                            title = {
                                Text(
                                    text = "Descripción del bache",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 18.sp
                                )
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = report.description.ifBlank { "Sin descripción detallada." },
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 20.sp
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = { showDescriptionDetail = false },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text("Cerrar", fontWeight = FontWeight.Bold)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    }

                    // Full Screen Image Preview Dialog
                    if (showImagePreview) {
                        Dialog(
                            onDismissRequest = { showImagePreview = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black)
                                    .clickable { showImagePreview = false }
                            ) {
                                val imageSource = if (report.imageUrl.isNotEmpty()) report.imageUrl else report.localImagePath
                                AsyncImage(
                                    model = imageSource,
                                    contentDescription = "Vista ampliada de evidencia",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .align(Alignment.Center),
                                    contentScale = ContentScale.Fit
                                )
                                
                                IconButton(
                                    onClick = { showImagePreview = false },
                                    modifier = Modifier
                                        .statusBarsPadding()
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                        .background(Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(50))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cerrar",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom Location Button on bottom-left, styled matching the theme
            if (hasLocationPermission) {
                FloatingActionButton(
                    onClick = {
                        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                        try {
                            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                                location?.let {
                                    val userLatLng = LatLng(it.latitude, it.longitude)
                                    scope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(userLatLng, 15f)
                                        )
                                    }
                                }
                            }
                        } catch (e: SecurityException) {
                            // Permission revoked
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MoradoPrimario,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, bottom = if (selectedReport != null) 296.dp else 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Mi ubicación"
                    )
                }
            }
        }
    }
}
