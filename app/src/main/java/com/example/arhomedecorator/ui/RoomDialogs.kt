package com.example.arhomedecorator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.arhomedecorator.R
import com.example.arhomedecorator.model.RoomDesign

@Composable
fun ArEntryOnboardingCard(
    isArSupported: Boolean,
    hasCameraPermission: Boolean,
    onAllowCameraClick: () -> Unit,
    onTakeWallPicClick: () -> Unit,
    onPickRoomPhotoClick: () -> Unit,
    onOpenStudioPreview: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (isArSupported) Icons.Rounded.CameraAlt else Icons.Outlined.AddAPhoto,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Text(
                    text = if (isArSupported && !hasCameraPermission) {
                        stringResource(R.string.camera_permission_title)
                    } else {
                        stringResource(R.string.ar_unsupported_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isArSupported && !hasCameraPermission) {
                        stringResource(R.string.camera_permission_rationale)
                    } else {
                        stringResource(R.string.ar_unsupported_body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (isArSupported && !hasCameraPermission) {
                    Button(
                        onClick = onAllowCameraClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("allow_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.allow_camera))
                    }
                    FilledTonalButton(
                        onClick = onTakeWallPicClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("take_wall_pic_button")
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.take_wall_pic))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickRoomPhotoClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_room_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pick Photo")
                        }
                        OutlinedButton(
                            onClick = onOpenStudioPreview,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_studio_button")
                        ) {
                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Studio")
                        }
                    }
                } else {
                    Button(
                        onClick = onTakeWallPicClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("take_wall_pic_button")
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.take_wall_pic))
                    }
                    OutlinedButton(
                        onClick = onPickRoomPhotoClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_room_photo_button")
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.pick_room_photo))
                    }
                    OutlinedButton(
                        onClick = onOpenStudioPreview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_studio_button")
                    ) {
                        Icon(Icons.Rounded.ViewInAr, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.open_studio_preview))
                    }
                }

                TextButton(
                    onClick = onOpenPrivacyPolicy,
                    modifier = Modifier.testTag("onboarding_privacy_button")
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy & Data Safety")
                }
            }
        }
    }
}

@Composable
fun RoomsManagerDialog(
    activeRoom: RoomDesign,
    savedRooms: List<RoomDesign>,
    isDemoMode: Boolean,
    onDismiss: () -> Unit,
    onCreateRoom: (String) -> Unit,
    onSelectRoom: (String) -> Unit,
    onRenameActiveRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onOpenCloudNotice: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    var newRoomName by remember { mutableStateOf("") }
    var renameText by remember(activeRoom.id) { mutableStateOf(activeRoom.name) }
    var editingName by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rooms & Workspace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Demo mode toggle
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Demo Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try tools without saving beyond this session",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isDemoMode,
                            onCheckedChange = onToggleDemoMode,
                            modifier = Modifier.testTag("demo_mode_switch")
                        )
                    }
                }

                // Rename current room
                if (editingName) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = { renameText = it },
                            label = { Text("Rename room") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rename_room_input")
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onRenameActiveRoom(renameText)
                                editingName = false
                            },
                            modifier = Modifier.testTag("confirm_rename_button")
                        ) { Text("Save") }
                    }
                } else if (!isDemoMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active: ${activeRoom.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { editingName = true },
                            modifier = Modifier.testTag("rename_room_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Rename active room")
                        }
                    }
                }

                // Create new named room
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newRoomName,
                        onValueChange = { newRoomName = it },
                        label = { Text("New room name") },
                        placeholder = { Text("e.g. Bedroom") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_room_name_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onCreateRoom(newRoomName)
                            newRoomName = ""
                        },
                        modifier = Modifier.testTag("create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create room")
                    }
                }

                HorizontalDivider()

                Text("Saved Rooms (${savedRooms.size})", style = MaterialTheme.typography.labelMedium)
                LazyColumn(
                    modifier = Modifier.height(170.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(savedRooms, key = { it.id }) { room ->
                        val isActive = !isDemoMode && room.id == activeRoom.id
                        Card(
                            onClick = { onSelectRoom(room.id) },
                            modifier = Modifier.testTag("saved_room_${room.id}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Outlined.MeetingRoom,
                                    contentDescription = null,
                                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.name, fontWeight = FontWeight.Medium)
                                    val photoTag = if (!room.roomPhotoPath.isNullOrBlank()) "Wall Photo • " else ""
                                    val wallTag = if (room.walls.size > 1) "${room.walls.size} walls • " else ""
                                    Text(
                                        "$photoTag$wallTag${room.furniture.size} furniture • Local auto-save",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (savedRooms.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteRoom(room.id) },
                                        modifier = Modifier.testTag("delete_room_${room.id}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${room.name}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onOpenCloudNotice,
                        modifier = Modifier.testTag("cloud_backup_row")
                    ) {
                        Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cloud Sync")
                    }
                    TextButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier.testTag("sheet_privacy_button")
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Privacy")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_rooms_dialog")) {
                Text("Done")
            }
        }
    )
}

@Composable
fun CloudNoticeDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cloud_notice_title)) },
        text = { Text(stringResource(R.string.cloud_notice_body)) },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_cloud_dialog")) {
                Text("OK")
            }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.privacy_policy_title)) },
        text = { Text(stringResource(R.string.privacy_policy_body)) },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_privacy_dialog")) {
                Text("Close")
            }
        }
    )
}
