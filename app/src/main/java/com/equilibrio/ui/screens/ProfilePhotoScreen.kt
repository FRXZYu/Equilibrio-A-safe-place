package com.equilibrio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.equilibrio.data.ProfilePhotoStorage
import com.equilibrio.ui.components.bouncyClick
import com.equilibrio.ui.components.bouncyScale
import com.equilibrio.ui.components.rememberBounceInteractionSource
import com.equilibrio.ui.theme.equilibrioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfilePhotoScreen(
  currentPhotoUri: String?,
  onPhotoSelected: (String?) -> Unit,
  onContinue: (String?) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var selectedUri by remember {
    mutableStateOf<Uri?>(
      ProfilePhotoStorage.resolveHighResPhotoUrl(currentPhotoUri)?.let { raw ->
        runCatching { Uri.parse(raw) }.getOrNull()
      }
    )
  }
  var imageLoadFailed by remember { mutableStateOf(false) }
  var isCopyingPhoto by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      isCopyingPhoto = true
      scope.launch {
        val durableUriString = withContext(Dispatchers.IO) {
          ProfilePhotoStorage.persistPickedPhotoToInternalStorage(context, uri) ?: uri.toString()
        }
        val parsed = runCatching { Uri.parse(durableUriString) }.getOrNull() ?: uri
        selectedUri = parsed
        imageLoadFailed = false
        isCopyingPhoto = false
        onPhotoSelected(durableUriString)
      }
    }
  }

  val launchPicker = {
    if (!isCopyingPhoto) {
      runCatching {
        photoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.canvasBackground)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "Foto de perfil",
        style = MaterialTheme.typography.displayMedium.copy(
          fontWeight = FontWeight.Bold
        ),
        color = eqColors.textPrimary
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Elige una foto para tu avatar o sáltalo por ahora si prefieres.",
        style = MaterialTheme.typography.bodyLarge,
        color = eqColors.textSecondary
      )

      Spacer(modifier = Modifier.height(48.dp))

      // Circular Photo Frame with Monochrome Tonal Surface
      Box(
        modifier = Modifier
          .size(170.dp)
          .clip(CircleShape)
          .background(eqColors.surfaceCard)
          .bouncyClick { launchPicker() }
          .testTag("circular_profile_avatar"),
        contentAlignment = Alignment.Center
      ) {
        if (selectedUri != null && !imageLoadFailed) {
          AsyncImage(
            model = selectedUri,
            contentDescription = "Foto de perfil",
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.35f),
            onError = { imageLoadFailed = true },
            modifier = Modifier.fillMaxSize()
          )
        } else {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Outlined.Person,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Toca para elegir",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = eqColors.textSecondary
            )
          }
        }

        // Camera badge icon overlay
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(10.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceElevated),
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(eqColors.accentPrimary),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CameraAlt,
              contentDescription = null,
              tint = eqColors.onAccentPrimary,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      val galleryBtnInteraction = rememberBounceInteractionSource()
      Button(
        onClick = { launchPicker() },
        interactionSource = galleryBtnInteraction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.surfaceCard,
          contentColor = eqColors.textPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .bouncyScale(galleryBtnInteraction)
          .testTag("btn_pick_gallery")
      ) {
        Icon(
          imageVector = Icons.Default.AddPhotoAlternate,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (selectedUri == null) "Elegir de la galería" else "Cambiar foto",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
      }
    }

    // Bottom buttons: Continue and Saltar (Skip)
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      val continueInteraction = rememberBounceInteractionSource()
      Button(
        onClick = {
          onContinue(selectedUri?.toString())
        },
        interactionSource = continueInteraction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.accentPrimary,
          contentColor = eqColors.onAccentPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .bouncyScale(continueInteraction)
          .testTag("btn_continue_photo")
      ) {
        Text(
          text = "Continuar",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(20.dp)
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      val skipInteraction = rememberBounceInteractionSource()
      Button(
        onClick = {
          onContinue(null)
        },
        interactionSource = skipInteraction,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = eqColors.surfaceCard,
          contentColor = eqColors.textSecondary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .bouncyScale(skipInteraction)
          .testTag("btn_skip_photo")
      ) {
        Text(
          text = "Saltar",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
        )
      }
    }
  }
}
