package com.example.arhomedecorator.data

import android.content.Context
import android.graphics.Color as AndroidColor
import com.example.arhomedecorator.model.BudgetEstimate
import com.example.arhomedecorator.model.FurnitureCatalogItem
import com.example.arhomedecorator.model.FurnitureCategory
import com.example.arhomedecorator.model.FurnitureMeshKind
import com.example.arhomedecorator.model.PlacedFurniture
import com.example.arhomedecorator.model.PresetPlacementSpec
import com.example.arhomedecorator.model.RoomStylePreset
import com.example.arhomedecorator.model.WallPatternSpec
import com.example.arhomedecorator.model.WallPatternStyle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

object BuiltInCatalog {

    val wallPatterns: List<WallPatternSpec> = listOf(
        WallPatternSpec("subway_tile", "Subway Tile", WallPatternStyle.SUBWAY_TILE, 0xFFF4F1EAL, 0xFFCCC6BCL),
        WallPatternSpec("terracotta_brick", "Terracotta Brick", WallPatternStyle.TERRACOTTA_BRICK, 0xFFB85D43L, 0xFFE5D7C8L),
        WallPatternSpec("herringbone_oak", "Herringbone Oak", WallPatternStyle.HERRINGBONE_OAK, 0xFFC79B6BL, 0xFF8B6239L),
        WallPatternSpec("carrara_marble", "Carrara Marble", WallPatternStyle.CARRARA_MARBLE, 0xFFF7F6F2L, 0xFFB5B8BCL),
        WallPatternSpec("terrazzo_speckle", "Terrazzo Speckle", WallPatternStyle.TERRAZZO_SPECKLE, 0xFFECE6DCL, 0xFFC85A32L),
        WallPatternSpec("fluted_wood", "Fluted Walnut", WallPatternStyle.FLUTED_WOOD, 0xFF7B5438L, 0xFF4F3421L),
        WallPatternSpec("geometric_hex", "Geometric Hex", WallPatternStyle.GEOMETRIC_HEX, 0xFF2D4C44L, 0xFFD9C7A3L),
        WallPatternSpec("linen_weave", "Warm Linen", WallPatternStyle.LINEN_WEAVE, 0xFFE8DFD1L, 0xFFC4B6A2L),
        WallPatternSpec("botanical_sage", "Botanical Sage", WallPatternStyle.BOTANICAL_SAGE, 0xFF758E7DL, 0xFFEBF0E8L),
        WallPatternSpec("concrete_loft", "Concrete Loft", WallPatternStyle.CONCRETE_LOFT, 0xFFA2A5A6L, 0xFF75787AL),
        WallPatternSpec("chevron_slate", "Chevron Slate", WallPatternStyle.CHEVRON_SLATE, 0xFF3E4E59L, 0xFFBAC4CBL),
        WallPatternSpec("moroccan_arch", "Moroccan Arch", WallPatternStyle.MOROCCAN_ARCH, 0xFFD98A6CL, 0xFFF7EDE2L)
    )

    val defaultFurniture: List<FurnitureCatalogItem> = listOf(
        FurnitureCatalogItem(
            id = "sofa_nordic",
            name = "Nordic 3-Seat Sofa",
            category = FurnitureCategory.SEATING,
            meshKind = FurnitureMeshKind.SOFA,
            priceRange = "$680 – $950",
            widthCm = 210, heightCm = 82, depthCm = 90,
            primaryColorArgb = 0xFFD8CFC2L,
            accentColorArgb = 0xFF6B4F3BL,
            subtitle = "Boucle fabric • oak legs"
        ),
        FurnitureCatalogItem(
            id = "chair_lounge",
            name = "Terracotta Lounge Chair",
            category = FurnitureCategory.SEATING,
            meshKind = FurnitureMeshKind.ARMCHAIR,
            priceRange = "$240 – $380",
            widthCm = 78, heightCm = 80, depthCm = 82,
            primaryColorArgb = 0xFFC85A32L,
            accentColorArgb = 0xFF4F3421L,
            subtitle = "Curved shell • walnut base"
        ),
        FurnitureCatalogItem(
            id = "chair_dining",
            name = "Spindle Dining Chair",
            category = FurnitureCategory.SEATING,
            meshKind = FurnitureMeshKind.DINING_CHAIR,
            priceRange = "$110 – $175",
            widthCm = 48, heightCm = 84, depthCm = 52,
            primaryColorArgb = 0xFFB68A5AL,
            accentColorArgb = 0xFF5D4029L,
            subtitle = "Solid ash wood"
        ),
        FurnitureCatalogItem(
            id = "table_coffee",
            name = "Round Oak Coffee Table",
            category = FurnitureCategory.TABLES,
            meshKind = FurnitureMeshKind.COFFEE_TABLE,
            priceRange = "$180 – $290",
            widthCm = 95, heightCm = 42, depthCm = 95,
            primaryColorArgb = 0xFFC29563L,
            accentColorArgb = 0xFF6D4C2EL,
            subtitle = "Chamfered top • 3 legs"
        ),
        FurnitureCatalogItem(
            id = "table_dining",
            name = "6-Person Dining Table",
            category = FurnitureCategory.TABLES,
            meshKind = FurnitureMeshKind.DINING_TABLE,
            priceRange = "$520 – $840",
            widthCm = 180, heightCm = 75, depthCm = 95,
            primaryColorArgb = 0xFF9C6D44L,
            accentColorArgb = 0xFF33373AL,
            subtitle = "Walnut veneer • steel frame"
        ),
        FurnitureCatalogItem(
            id = "table_side",
            name = "Travertine Side Table",
            category = FurnitureCategory.TABLES,
            meshKind = FurnitureMeshKind.SIDE_TABLE,
            priceRange = "$120 – $195",
            widthCm = 45, heightCm = 55, depthCm = 45,
            primaryColorArgb = 0xFFE5DDD0L,
            accentColorArgb = 0xFFB5AA98L,
            subtitle = "Honed stone plinth"
        ),
        FurnitureCatalogItem(
            id = "storage_bookshelf",
            name = "Open Studio Bookshelf",
            category = FurnitureCategory.STORAGE,
            meshKind = FurnitureMeshKind.BOOKSHELF,
            priceRange = "$260 – $410",
            widthCm = 100, heightCm = 185, depthCm = 36,
            primaryColorArgb = 0xFF7D583BL,
            accentColorArgb = 0xFF2B2F31L,
            subtitle = "5 tiers • powder-coated steel"
        ),
        FurnitureCatalogItem(
            id = "storage_tv_console",
            name = "Fluted Media Console",
            category = FurnitureCategory.STORAGE,
            meshKind = FurnitureMeshKind.TV_CONSOLE,
            priceRange = "$340 – $560",
            widthCm = 160, heightCm = 52, depthCm = 42,
            primaryColorArgb = 0xFF6B4830L,
            accentColorArgb = 0xFFCFA76EL,
            subtitle = "Sliding doors • brass pulls"
        ),
        FurnitureCatalogItem(
            id = "storage_nightstand",
            name = "Minimal Nightstand",
            category = FurnitureCategory.STORAGE,
            meshKind = FurnitureMeshKind.NIGHTSTAND,
            priceRange = "$130 – $210",
            widthCm = 50, heightCm = 56, depthCm = 42,
            primaryColorArgb = 0xFFD9C3A3L,
            accentColorArgb = 0xFF5D4632L,
            subtitle = "2 soft-close drawers"
        ),
        FurnitureCatalogItem(
            id = "bed_platform",
            name = "Queen Platform Bed",
            category = FurnitureCategory.SEATING,
            meshKind = FurnitureMeshKind.BED_FRAME,
            priceRange = "$740 – $1,250",
            widthCm = 165, heightCm = 98, depthCm = 212,
            primaryColorArgb = 0xFFC9C4BBL,
            accentColorArgb = 0xFF5A402CL,
            subtitle = "Upholstered headboard"
        ),
        FurnitureCatalogItem(
            id = "lamp_floor",
            name = "Brass Arc Floor Lamp",
            category = FurnitureCategory.LIGHTING,
            meshKind = FurnitureMeshKind.FLOOR_LAMP,
            priceRange = "$145 – $240",
            widthCm = 48, heightCm = 172, depthCm = 48,
            primaryColorArgb = 0xFFD1A954L,
            accentColorArgb = 0xFFFBF3DEL,
            subtitle = "Warm linen diffuser"
        ),
        FurnitureCatalogItem(
            id = "lamp_table",
            name = "Ceramic Table Lamp",
            category = FurnitureCategory.LIGHTING,
            meshKind = FurnitureMeshKind.TABLE_LAMP,
            priceRange = "$65 – $115",
            widthCm = 30, heightCm = 46, depthCm = 30,
            primaryColorArgb = 0xFF4A6B5DL,
            accentColorArgb = 0xFFF8F2E4L,
            subtitle = "Glazed stoneware base"
        ),
        FurnitureCatalogItem(
            id = "decor_rug",
            name = "Woven Berber Area Rug",
            category = FurnitureCategory.DECOR,
            meshKind = FurnitureMeshKind.AREA_RUG,
            priceRange = "$160 – $320",
            widthCm = 230, heightCm = 2, depthCm = 160,
            primaryColorArgb = 0xFFEDE6D9L,
            accentColorArgb = 0xFF48443EL,
            subtitle = "230 × 160 cm • flatweave"
        ),
        FurnitureCatalogItem(
            id = "decor_plant",
            name = "Fiddle Leaf Fig",
            category = FurnitureCategory.DECOR,
            meshKind = FurnitureMeshKind.POTTED_PLANT,
            priceRange = "$55 – $120",
            widthCm = 52, heightCm = 135, depthCm = 52,
            primaryColorArgb = 0xFF41744CL,
            accentColorArgb = 0xFFC56C47L,
            subtitle = "Terracotta planter"
        ),
        FurnitureCatalogItem(
            id = "decor_mirror",
            name = "Arch Floor Mirror",
            category = FurnitureCategory.DECOR,
            meshKind = FurnitureMeshKind.ACCENT_MIRROR,
            priceRange = "$140 – $260",
            widthCm = 75, heightCm = 180, depthCm = 6,
            primaryColorArgb = 0xFFB8D0D8L,
            accentColorArgb = 0xFF333638L,
            subtitle = "Matte black frame"
        ),
        FurnitureCatalogItem(
            id = "decor_wall_art",
            name = "Framed Abstract Canvas",
            category = FurnitureCategory.DECOR,
            meshKind = FurnitureMeshKind.WALL_ART,
            priceRange = "$75 – $165",
            widthCm = 90, heightCm = 110, depthCm = 4,
            primaryColorArgb = 0xFFE8C8A9L,
            accentColorArgb = 0xFF2B4C43L,
            subtitle = "Oak gallery frame"
        )
    )

    val stylePresets: List<RoomStylePreset> = listOf(
        RoomStylePreset(
            id = "japandi_warmth",
            name = "Japandi Calm",
            subtitle = "Warm linen • Oak & boucle",
            wallColorArgb = 0xFFE8DFD1L,
            wallPatternId = "linen_weave",
            wallOpacity = 0.68f,
            furniture = listOf(
                PresetPlacementSpec("decor_rug", 0.50f, 0.77f, 0f, 1.0f),
                PresetPlacementSpec("sofa_nordic", 0.48f, 0.64f, 0f, 1.0f),
                PresetPlacementSpec("table_coffee", 0.50f, 0.76f, 0f, 0.95f),
                PresetPlacementSpec("decor_plant", 0.79f, 0.64f, 0f, 1.0f)
            )
        ),
        RoomStylePreset(
            id = "mid_century_terracotta",
            name = "Mid-Century",
            subtitle = "Terracotta • Walnut & brass",
            wallColorArgb = 0xFFC85A32L,
            wallPatternId = null,
            wallOpacity = 0.68f,
            furniture = listOf(
                PresetPlacementSpec("storage_tv_console", 0.44f, 0.60f, 0f, 1.0f),
                PresetPlacementSpec("chair_lounge", 0.74f, 0.70f, 330f, 1.0f),
                PresetPlacementSpec("table_coffee", 0.46f, 0.76f, 0f, 0.95f),
                PresetPlacementSpec("lamp_floor", 0.20f, 0.61f, 0f, 1.0f)
            )
        ),
        RoomStylePreset(
            id = "industrial_loft",
            name = "Loft Studio",
            subtitle = "Concrete • Steel & slate",
            wallColorArgb = 0xFF3E4E59L,
            wallPatternId = "concrete_loft",
            wallOpacity = 0.72f,
            furniture = listOf(
                PresetPlacementSpec("storage_bookshelf", 0.21f, 0.59f, 12f, 1.0f),
                PresetPlacementSpec("table_dining", 0.56f, 0.72f, 0f, 0.95f),
                PresetPlacementSpec("chair_dining", 0.36f, 0.74f, 80f, 1.0f),
                PresetPlacementSpec("decor_mirror", 0.80f, 0.60f, 345f, 1.0f)
            )
        ),
        RoomStylePreset(
            id = "coastal_botanical",
            name = "Sage Retreat",
            subtitle = "Botanical • Travertine & stoneware",
            wallColorArgb = 0xFF4A6B5DL,
            wallPatternId = "botanical_sage",
            wallOpacity = 0.70f,
            furniture = listOf(
                PresetPlacementSpec("bed_platform", 0.46f, 0.68f, 0f, 0.95f),
                PresetPlacementSpec("storage_nightstand", 0.76f, 0.64f, 0f, 1.0f),
                PresetPlacementSpec("lamp_table", 0.76f, 0.64f, 0f, 1.0f),
                PresetPlacementSpec("decor_plant", 0.19f, 0.65f, 0f, 1.0f)
            )
        )
    )

    fun parsePriceRangeUsd(priceRange: String): IntRange {
        val numbers = Regex("[0-9,]+").findAll(priceRange)
            .mapNotNull { it.value.replace(",", "").toIntOrNull() }
            .toList()
        return when {
            numbers.size >= 2 -> numbers[0]..numbers[1]
            numbers.size == 1 -> numbers[0]..numbers[0]
            else -> 0..0
        }
    }

    fun calculateRoomBudget(
        furniture: List<PlacedFurniture>,
        catalog: List<FurnitureCatalogItem>
    ): BudgetEstimate {
        val byId = catalog.associateBy { it.id }
        var minTotal = 0
        var maxTotal = 0
        furniture.forEach { placed ->
            val item = byId[placed.catalogId] ?: return@forEach
            val range = parsePriceRangeUsd(item.priceRange)
            minTotal += range.first
            maxTotal += range.last
        }
        return BudgetEstimate(minUsd = minTotal, maxUsd = maxTotal, itemCount = furniture.size)
    }

    /** Recommends top harmonious furniture items that complement the current wall color & finish. */
    fun findRecommendedCatalogIds(
        wallColorArgb: Long,
        wallPatternId: String?,
        catalog: List<FurnitureCatalogItem>
    ): Set<String> {
        val effectiveColor = wallPatterns.firstOrNull { it.id == wallPatternId }?.baseColorArgb ?: wallColorArgb
        val wallHsv = FloatArray(3)
        AndroidColor.colorToHSV(effectiveColor.toInt(), wallHsv)
        val wallBright = wallHsv[2]
        val wallSat = wallHsv[1]

        return catalog
            .sortedByDescending { item ->
                val itemHsv = FloatArray(3)
                AndroidColor.colorToHSV(item.primaryColorArgb.toInt(), itemHsv)
                val lumDiff = abs(wallBright - itemHsv[2]) // Tonal contrast looks balanced
                val satBalance = 1f - abs((wallSat + itemHsv[1]) * 0.5f - 0.35f)
                val hueDiff = abs(wallHsv[0] - itemHsv[0]).let { minOf(it, 360f - it) } / 180f
                // Warm neutrals & tonal contrast score higher; avoid identical oversaturated clashes
                lumDiff * 1.4f + satBalance * 0.8f + (if (itemHsv[1] < 0.25f) 0.45f else hueDiff * 0.6f)
            }
            .take(4)
            .map { it.id }
            .toSet()
    }

    /** Detects overlapping floor footprints (ignoring flat rugs and elevated items > 35cm off floor). */
    fun detectFurnitureOverlaps(furniture: List<PlacedFurniture>): Set<String> {
        val floorItems = furniture.filter {
            it.meshKind != FurnitureMeshKind.AREA_RUG && it.elevationCm < 35f
        }
        val overlapping = mutableSetOf<String>()
        for (i in floorItems.indices) {
            for (j in i + 1 until floorItems.size) {
                val a = floorItems[i]
                val b = floorItems[j]
                val minSepX = ((a.scaledWidthCm + b.scaledWidthCm) / 2f) / 420f
                val minSepY = ((a.scaledDepthCm + b.scaledDepthCm) / 2f) / 420f
                val dx = abs(a.normX - b.normX) / minSepX.coerceAtLeast(0.05f)
                val dy = abs(a.normY - b.normY) / minSepY.coerceAtLeast(0.05f)
                if (hypot(dx, dy) < 0.88f) {
                    overlapping.add(a.instanceId)
                    overlapping.add(b.instanceId)
                }
            }
        }
        return overlapping
    }

    fun loadCachedOrDefaultCatalog(context: Context): List<FurnitureCatalogItem> {
        val cacheFile = File(context.filesDir, "catalogue_cache.json")
        if (!cacheFile.exists()) {
            saveCatalogCache(cacheFile, defaultFurniture)
            return defaultFurniture
        }
        return try {
            val arr = JSONArray(cacheFile.readText())
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        FurnitureCatalogItem(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            category = FurnitureCategory.entries.firstOrNull {
                                it.name == obj.optString("category")
                            } ?: FurnitureCategory.DECOR,
                            meshKind = FurnitureMeshKind.entries.firstOrNull {
                                it.name == obj.optString("meshKind")
                            } ?: FurnitureMeshKind.COFFEE_TABLE,
                            priceRange = obj.getString("priceRange"),
                            widthCm = obj.getInt("widthCm"),
                            heightCm = obj.getInt("heightCm"),
                            depthCm = obj.getInt("depthCm"),
                            primaryColorArgb = obj.getLong("primaryColorArgb"),
                            accentColorArgb = obj.getLong("accentColorArgb"),
                            subtitle = obj.optString("subtitle")
                        )
                    )
                }
            }
            if (parsed.size >= 15) parsed else defaultFurniture
        } catch (_: Exception) {
            defaultFurniture
        }
    }

    private fun saveCatalogCache(file: File, items: List<FurnitureCatalogItem>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("category", item.category.name)
                        put("meshKind", item.meshKind.name)
                        put("priceRange", item.priceRange)
                        put("widthCm", item.widthCm)
                        put("heightCm", item.heightCm)
                        put("depthCm", item.depthCm)
                        put("primaryColorArgb", item.primaryColorArgb)
                        put("accentColorArgb", item.accentColorArgb)
                        put("subtitle", item.subtitle)
                    }
                )
            }
            file.writeText(arr.toString())
        }
    }
}
