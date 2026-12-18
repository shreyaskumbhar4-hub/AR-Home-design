package com.example.arhomedecorator.data

import android.content.Context
import android.net.Uri
import com.example.arhomedecorator.model.EraserStroke
import com.example.arhomedecorator.model.FurnitureMeshKind
import com.example.arhomedecorator.model.NormalizedPoint
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.WallSurfaceConfig
import com.example.arhomedecorator.render.WallPatternGenerator
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class StoredWorkspace(
    val activeRoomId: String,
    val rooms: List<RoomDesign>
)

interface RoomStorageRepository {
    fun loadWorkspace(): StoredWorkspace
    fun saveRoom(room: RoomDesign)
    fun setActiveRoomId(roomId: String)
    fun deleteRoom(roomId: String)
    fun importWallImage(uri: Uri): String?
    fun createTempCameraCaptureFile(): File
    fun finalizeCapturedRoomPhoto(tempFile: File): String?
    fun importRoomPhoto(uri: Uri): String?
}

class LocalRoomStorageRepository(private val context: Context) : RoomStorageRepository {

    private val workspaceFile: File
        get() = File(context.filesDir, "rooms_workspace.json")

    private val importsDir: File
        get() = File(context.filesDir, "wall_imports").apply { mkdirs() }

    private val roomPhotosDir: File
        get() = File(context.filesDir, "room_photos").apply { mkdirs() }

    private val cameraCapturesDir: File
        get() = File(context.cacheDir, "camera_captures").apply { mkdirs() }

    @Synchronized
    override fun loadWorkspace(): StoredWorkspace {
        if (!workspaceFile.exists()) {
            val defaultRoom = RoomDesign(id = "living_room", name = "Living Room")
            val initial = StoredWorkspace(activeRoomId = defaultRoom.id, rooms = listOf(defaultRoom))
            writeWorkspace(initial)
            return initial
        }
        return try {
            val root = JSONObject(workspaceFile.readText())
            val activeId = root.optString("activeRoomId", "")
            val roomsArr = root.optJSONArray("rooms") ?: JSONArray()
            val rooms = buildList {
                for (i in 0 until roomsArr.length()) {
                    parseRoom(roomsArr.getJSONObject(i))?.let { add(it) }
                }
            }
            if (rooms.isEmpty()) {
                val fallback = RoomDesign(id = "living_room", name = "Living Room")
                StoredWorkspace(activeRoomId = fallback.id, rooms = listOf(fallback))
            } else {
                val resolvedActive = if (rooms.any { it.id == activeId }) activeId else rooms.first().id
                StoredWorkspace(activeRoomId = resolvedActive, rooms = rooms)
            }
        } catch (_: Exception) {
            val fallback = RoomDesign(id = "living_room", name = "Living Room")
            StoredWorkspace(activeRoomId = fallback.id, rooms = listOf(fallback))
        }
    }

    @Synchronized
    override fun saveRoom(room: RoomDesign) {
        val current = loadWorkspace()
        val updatedRooms = current.rooms.toMutableList()
        val idx = updatedRooms.indexOfFirst { it.id == room.id }
        if (idx >= 0) {
            updatedRooms[idx] = room
        } else {
            updatedRooms.add(0, room)
        }
        writeWorkspace(StoredWorkspace(activeRoomId = room.id, rooms = updatedRooms))
    }

    @Synchronized
    override fun setActiveRoomId(roomId: String) {
        val current = loadWorkspace()
        if (current.rooms.any { it.id == roomId }) {
            writeWorkspace(current.copy(activeRoomId = roomId))
        }
    }

    @Synchronized
    override fun deleteRoom(roomId: String) {
        val current = loadWorkspace()
        val remaining = current.rooms.filterNot { it.id == roomId }.ifEmpty {
            listOf(RoomDesign(id = "living_room", name = "Living Room"))
        }
        val nextActive = if (current.activeRoomId == roomId || remaining.none { it.id == current.activeRoomId }) {
            remaining.first().id
        } else {
            current.activeRoomId
        }
        writeWorkspace(StoredWorkspace(activeRoomId = nextActive, rooms = remaining))
    }

    override fun importWallImage(uri: Uri): String? {
        return try {
            val target = File(importsDir, "wall_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            target.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    override fun createTempCameraCaptureFile(): File {
        return File(cameraCapturesDir, "capture_${UUID.randomUUID()}.jpg")
    }

    override fun finalizeCapturedRoomPhoto(tempFile: File): String? {
        if (!tempFile.exists() || tempFile.length() <= 0L) return null
        val target = File(roomPhotosDir, "room_${UUID.randomUUID()}.jpg")
        val ok = WallPatternGenerator.saveUprightJpeg(tempFile, target)
        runCatching { tempFile.delete() }
        return if (ok) target.absolutePath else null
    }

    override fun importRoomPhoto(uri: Uri): String? {
        return try {
            val temp = createTempCameraCaptureFile()
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            finalizeCapturedRoomPhoto(temp)
        } catch (_: Exception) {
            null
        }
    }

    private fun writeWorkspace(workspace: StoredWorkspace) {
        val root = JSONObject().apply {
            put("activeRoomId", workspace.activeRoomId)
            put("rooms", JSONArray().apply {
                workspace.rooms.forEach { put(serializeRoom(it)) }
            })
        }
        val tmp = File(context.filesDir, "rooms_workspace.json.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(workspaceFile)) {
            workspaceFile.writeText(root.toString())
            tmp.delete()
        }
    }

    private fun serializeRoom(room: RoomDesign): JSONObject = JSONObject().apply {
        put("id", room.id)
        put("name", room.name)
        put("activeWallId", room.activeWallId)
        room.roomPhotoPath?.let { put("roomPhotoPath", it) }
        put("floorPitchDeg", room.floorPitchDeg.toDouble())
        put("updatedAtMillis", room.updatedAtMillis)
        put("walls", JSONArray().apply {
            room.walls.forEach { put(serializeWall(it)) }
        })
        put("furniture", JSONArray().apply {
            room.furniture.forEach { item ->
                put(JSONObject().apply {
                    put("instanceId", item.instanceId)
                    put("catalogId", item.catalogId)
                    put("name", item.name)
                    put("meshKind", item.meshKind.name)
                    put("normX", item.normX.toDouble())
                    put("normY", item.normY.toDouble())
                    put("worldX", item.worldX.toDouble())
                    put("worldY", item.worldY.toDouble())
                    put("worldZ", item.worldZ.toDouble())
                    put("rotationDeg", item.rotationDeg.toDouble())
                    put("scale", item.scale.toDouble())
                    put("elevationCm", item.elevationCm.toDouble())
                    put("tiltDeg", item.tiltDeg.toDouble())
                    put("baseWidthCm", item.baseWidthCm)
                    put("baseHeightCm", item.baseHeightCm)
                    put("baseDepthCm", item.baseDepthCm)
                    put("primaryColorArgb", item.primaryColorArgb)
                    put("accentColorArgb", item.accentColorArgb)
                })
            }
        })
    }

    private fun parseRoom(obj: JSONObject): RoomDesign? {
        val id = obj.optString("id")
        val name = obj.optString("name")
        if (id.isBlank() || name.isBlank()) return null

        val wallsArr = obj.optJSONArray("walls")
        val parsedWalls = buildList {
            if (wallsArr != null) {
                for (i in 0 until wallsArr.length()) {
                    val wObj = wallsArr.optJSONObject(i) ?: continue
                    add(parseWall(wObj, defaultId = "wall_${i + 1}", defaultName = "Wall ${i + 1}"))
                }
            } else {
                val legacyWall = obj.optJSONObject("wall") ?: JSONObject()
                add(parseWall(legacyWall, defaultId = "wall_1", defaultName = "Wall 1"))
            }
        }.ifEmpty { listOf(WallSurfaceConfig()) }
        val activeWallId = obj.optString("activeWallId", "").takeIf { candidate ->
            parsedWalls.any { it.id == candidate }
        } ?: parsedWalls.first().id

        val furniture = mutableListOf<PlacedFurniture>()
        val furnArr = obj.optJSONArray("furniture")
        if (furnArr != null) {
            for (i in 0 until furnArr.length()) {
                val f = furnArr.getJSONObject(i)
                furniture.add(
                    PlacedFurniture(
                        instanceId = f.getString("instanceId"),
                        catalogId = f.getString("catalogId"),
                        name = f.getString("name"),
                        meshKind = FurnitureMeshKind.entries.firstOrNull {
                            it.name == f.optString("meshKind")
                        } ?: FurnitureMeshKind.SOFA,
                        normX = f.optDouble("normX", 0.5).toFloat(),
                        normY = f.optDouble("normY", 0.65).toFloat(),
                        worldX = f.optDouble("worldX", 0.0).toFloat(),
                        worldY = f.optDouble("worldY", 0.0).toFloat(),
                        worldZ = f.optDouble("worldZ", -1.8).toFloat(),
                        rotationDeg = f.optDouble("rotationDeg", 0.0).toFloat(),
                        scale = f.optDouble("scale", 1.0).toFloat(),
                        elevationCm = f.optDouble("elevationCm", 0.0).toFloat(),
                        tiltDeg = f.optDouble("tiltDeg", 0.0).toFloat(),
                        baseWidthCm = f.optInt("baseWidthCm", 80),
                        baseHeightCm = f.optInt("baseHeightCm", 80),
                        baseDepthCm = f.optInt("baseDepthCm", 80),
                        primaryColorArgb = f.optLong("primaryColorArgb", 0xFFC85A32L),
                        accentColorArgb = f.optLong("accentColorArgb", 0xFF4F3421L)
                    )
                )
            }
        }
        val roomPhotoPath = if (obj.has("roomPhotoPath") && !obj.isNull("roomPhotoPath")) {
            obj.optString("roomPhotoPath").takeIf { it.isNotBlank() }
        } else null
        return RoomDesign(
            id = id,
            name = name,
            walls = parsedWalls,
            activeWallId = activeWallId,
            furniture = furniture,
            roomPhotoPath = roomPhotoPath,
            floorPitchDeg = obj.optDouble("floorPitchDeg", 0.0).toFloat(),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun serializeWall(wall: WallSurfaceConfig): JSONObject = JSONObject().apply {
        put("id", wall.id)
        put("name", wall.name)
        put("colorArgb", wall.colorArgb)
        put("opacity", wall.opacity.toDouble())
        wall.patternId?.let { put("patternId", it) }
        wall.customImagePath?.let { put("customImagePath", it) }
        put("manualCorners", JSONArray().apply {
            wall.manualCorners.forEach { pt ->
                put(JSONObject().apply {
                    put("x", pt.x.toDouble())
                    put("y", pt.y.toDouble())
                })
            }
        })
        put("eraserStrokes", JSONArray().apply {
            wall.eraserStrokes.forEach { stroke ->
                put(JSONObject().apply {
                    put("brushRadiusNorm", stroke.brushRadiusNorm.toDouble())
                    put("points", JSONArray().apply {
                        stroke.points.forEach { pt ->
                            put(JSONObject().apply {
                                put("x", pt.x.toDouble())
                                put("y", pt.y.toDouble())
                            })
                        }
                    })
                })
            }
        })
    }

    private fun parseWall(wallObj: JSONObject, defaultId: String, defaultName: String): WallSurfaceConfig {
        val corners = mutableListOf<NormalizedPoint>()
        val cornersArr = wallObj.optJSONArray("manualCorners")
        if (cornersArr != null) {
            for (i in 0 until cornersArr.length()) {
                val c = cornersArr.getJSONObject(i)
                corners.add(NormalizedPoint(c.getDouble("x").toFloat(), c.getDouble("y").toFloat()))
            }
        }
        val strokes = mutableListOf<EraserStroke>()
        val strokesArr = wallObj.optJSONArray("eraserStrokes")
        if (strokesArr != null) {
            for (i in 0 until strokesArr.length()) {
                val s = strokesArr.getJSONObject(i)
                val pts = mutableListOf<NormalizedPoint>()
                val ptsArr = s.optJSONArray("points")
                if (ptsArr != null) {
                    for (j in 0 until ptsArr.length()) {
                        val p = ptsArr.getJSONObject(j)
                        pts.add(NormalizedPoint(p.getDouble("x").toFloat(), p.getDouble("y").toFloat()))
                    }
                }
                strokes.add(
                    EraserStroke(
                        points = pts,
                        brushRadiusNorm = s.optDouble("brushRadiusNorm", 0.045).toFloat()
                    )
                )
            }
        }
        return WallSurfaceConfig(
            id = wallObj.optString("id").takeIf { it.isNotBlank() } ?: defaultId,
            name = wallObj.optString("name").takeIf { it.isNotBlank() } ?: defaultName,
            colorArgb = wallObj.optLong("colorArgb", 0xFFE6DDD0L),
            opacity = wallObj.optDouble("opacity", 0.72).toFloat(),
            patternId = if (wallObj.has("patternId") && !wallObj.isNull("patternId")) wallObj.optString("patternId") else null,
            customImagePath = if (wallObj.has("customImagePath") && !wallObj.isNull("customImagePath")) wallObj.optString("customImagePath") else null,
            manualCorners = corners,
            eraserStrokes = strokes
        )
    }
}
