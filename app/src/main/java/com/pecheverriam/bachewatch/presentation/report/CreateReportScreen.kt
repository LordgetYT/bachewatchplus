package com.pecheverriam.bachewatch.presentation.report

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.pecheverriam.bachewatch.core.network.NetworkResult
import com.pecheverriam.bachewatch.core.utils.LocationUtils
import com.pecheverriam.bachewatch.core.utils.AddressFields
import com.pecheverriam.bachewatch.ui.theme.MoradoClaro
import com.pecheverriam.bachewatch.ui.theme.MoradoPrimario
import com.pecheverriam.bachewatch.ui.theme.AmarilloAcento
import com.pecheverriam.bachewatch.ui.theme.CremaFondo
import com.pecheverriam.bachewatch.ui.theme.TextoOscuro
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReportScreen(
    viewModel: CreateReportViewModel,
    initialLocation: LatLng?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val creationState by viewModel.creationState.collectAsState()
    val resolvedCoords by viewModel.resolvedCoordinates.collectAsState()
    val isGeocodingLoading by viewModel.isGeocodingLoading.collectAsState()

    val scope = rememberCoroutineScope()
    var showImagePickerDialog by remember { mutableStateOf(false) }

    var street by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var zipCode by remember { mutableStateOf("") }
    var isReverseGeocodingLoading by remember { mutableStateOf(false) }

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var description by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf("LOW") }

    val defaultLatLng = LatLng(19.4326, -99.1332)
    var markerLatLng by remember { mutableStateOf(initialLocation ?: defaultLatLng) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(markerLatLng, 15f)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoUri != null) {
            imageUri = tempPhotoUri
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val uri = createImageUri(context)
                tempPhotoUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Error al preparar la cámara", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(creationState) {
        when (creationState) {
            is NetworkResult.Success -> {
                Toast.makeText(context, "Reporte guardado con éxito", Toast.LENGTH_SHORT).show()
                viewModel.clearState()
                onBackClick()
            }
            is NetworkResult.Error -> {
                val error = (creationState as NetworkResult.Error).message ?: "Error desconocido"
                Toast.makeText(context, "Error: $error", Toast.LENGTH_LONG).show()
                viewModel.clearState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reportar Bache", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Regresar", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MoradoPrimario)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(CremaFondo)
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Evidencia Fotográfica",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MoradoPrimario
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, MoradoClaro, RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .clickable { showImagePickerDialog = true },
                contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Foto del bache",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Seleccionar foto",
                            tint = MoradoPrimario,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Presione para seleccionar fotografía",
                            color = MoradoPrimario,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = "Nivel de Severidad",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MoradoPrimario
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val levels = listOf("LOW", "MEDIUM", "HIGH")
                levels.forEach { level ->
                    val isSelected = severity == level
                    val buttonColor = if (isSelected) MoradoPrimario else Color.White
                    val textColor = if (isSelected) Color.White else MoradoPrimario
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(buttonColor)
                            .border(1.dp, MoradoPrimario, RoundedCornerShape(8.dp))
                            .clickable { severity = level }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when(level) {
                                "LOW" -> "Bajo"
                                "MEDIUM" -> "Medio"
                                else -> "Alto"
                            },
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Text(
                text = "Descripción del Incidente",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MoradoPrimario
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 200) description = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Escriba referencias o detalles del bache...") },
                maxLines = 3,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoradoPrimario,
                    unfocusedBorderColor = MoradoClaro,
                    focusedTextColor = TextoOscuro,
                    unfocusedTextColor = TextoOscuro,
                    focusedPlaceholderColor = Color.Gray,
                    unfocusedPlaceholderColor = Color.Gray
                ),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text("${description.length}/200", color = Color.Gray)
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dirección del Incidente",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MoradoPrimario
                )

                TextButton(
                    onClick = {
                        scope.launch {
                            isReverseGeocodingLoading = true
                            val fields = LocationUtils.reverseGeocode(context, markerLatLng.latitude, markerLatLng.longitude)
                            if (fields != null) {
                                street = fields.street
                                neighborhood = fields.neighborhood
                                city = fields.city
                                zipCode = fields.zipCode
                                Toast.makeText(context, "Dirección autocompletada", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "No se pudo obtener la dirección", Toast.LENGTH_SHORT).show()
                            }
                            isReverseGeocodingLoading = false
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MoradoPrimario),
                    enabled = !isReverseGeocodingLoading
                ) {
                    if (isReverseGeocodingLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Dirección Automática", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = street,
                onValueChange = { street = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Calle y Número") },
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoradoPrimario,
                    unfocusedBorderColor = MoradoClaro,
                    focusedTextColor = TextoOscuro,
                    unfocusedTextColor = TextoOscuro,
                    focusedLabelColor = MoradoPrimario,
                    unfocusedLabelColor = Color.Gray
                )
            )

            OutlinedTextField(
                value = neighborhood,
                onValueChange = { neighborhood = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Colonia / Localidad") },
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoradoPrimario,
                    unfocusedBorderColor = MoradoClaro,
                    focusedTextColor = TextoOscuro,
                    unfocusedTextColor = TextoOscuro,
                    focusedLabelColor = MoradoPrimario,
                    unfocusedLabelColor = Color.Gray
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Municipio / Del.") },
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoradoPrimario,
                        unfocusedBorderColor = MoradoClaro,
                        focusedTextColor = TextoOscuro,
                        unfocusedTextColor = TextoOscuro,
                        focusedLabelColor = MoradoPrimario,
                        unfocusedLabelColor = Color.Gray
                    )
                )

                OutlinedTextField(
                    value = zipCode,
                    onValueChange = { zipCode = it },
                    modifier = Modifier.weight(0.8f),
                    label = { Text("Código Postal") },
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoradoPrimario,
                        unfocusedBorderColor = MoradoClaro,
                        focusedTextColor = TextoOscuro,
                        unfocusedTextColor = TextoOscuro,
                        focusedLabelColor = MoradoPrimario,
                        unfocusedLabelColor = Color.Gray
                    )
                )
            }

            Text(
                text = "Arrastre el mapa para ajustar la posición exacta:",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MoradoClaro, RoundedCornerShape(12.dp))
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, scrollGesturesEnabled = true)
                ) {
                    Marker(
                        state = rememberMarkerState(position = markerLatLng),
                        title = "Ubicación del Bache"
                    )
                }
                
                LaunchedEffect(cameraPositionState.isMoving) {
                    if (!cameraPositionState.isMoving) {
                        markerLatLng = cameraPositionState.position.target
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val isSubmissionLoading = creationState is NetworkResult.Loading
            Button(
                onClick = {
                    if (imageUri == null) {
                        Toast.makeText(context, "Debe seleccionar una foto para enviar evidencia", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val combinedDescription = buildString {
                        if (street.isNotBlank() || neighborhood.isNotBlank() || city.isNotBlank() || zipCode.isNotBlank()) {
                            append("Ubicación: ")
                            if (street.isNotBlank()) append(street).append(", ")
                            if (neighborhood.isNotBlank()) append("Col. ").append(neighborhood).append(", ")
                            if (city.isNotBlank()) append(city).append(", ")
                            if (zipCode.isNotBlank()) append("CP ").append(zipCode)
                            append("\n\n")
                        }
                        append("Detalles: ").append(description)
                    }.trim()

                    viewModel.createReport(
                        context = context,
                        latitude = markerLatLng.latitude,
                        longitude = markerLatLng.longitude,
                        severity = severity,
                        description = combinedDescription,
                        imageUri = imageUri!!,
                        isOnline = true
                    )
                },
                enabled = !isSubmissionLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoradoPrimario),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isSubmissionLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = "Enviar Reporte",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }

    if (showImagePickerDialog) {
        val dialogActionColor = if (isSystemInDarkTheme()) MoradoClaro else MoradoPrimario
        AlertDialog(
            onDismissRequest = { showImagePickerDialog = false },
            title = { Text("Evidencia Fotográfica", fontWeight = FontWeight.Bold, color = dialogActionColor) },
            text = { Text("Elige cómo deseas agregar la evidencia del bache:") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImagePickerDialog = false
                        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                            try {
                                val uri = createImageUri(context)
                                tempPhotoUri = uri
                                cameraLauncher.launch(uri)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error al preparar la cámara", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text("Tomar Foto (Cámara)", color = dialogActionColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImagePickerDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Text("Seleccionar de Galería", color = dialogActionColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private fun createImageUri(context: Context): Uri {
    val tempFile = File.createTempFile("pothole_", ".jpg", context.cacheDir).apply {
        createNewFile()
        deleteOnExit()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile
    )
}
