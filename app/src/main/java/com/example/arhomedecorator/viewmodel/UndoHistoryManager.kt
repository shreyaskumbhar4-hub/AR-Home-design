package com.example.arhomedecorator.viewmodel

import com.example.arhomedecorator.model.RoomDesign
import com.example.arhomedecorator.model.RoomDesignSnapshot

class UndoHistoryManager(private val maxSteps: Int = MAX_UNDO_STEPS) {

    private val stack = ArrayDeque<RoomDesignSnapshot>()

    val canUndo: Boolean get() = stack.isNotEmpty()
    val size: Int get() = stack.size

    fun record(room: RoomDesign) {
        if (stack.size >= maxSteps) {
            stack.removeFirst()
        }
        stack.addLast(
            RoomDesignSnapshot(
                walls = room.walls.map { w ->
                    w.copy(
                        manualCorners = w.manualCorners.toList(),
                        eraserStrokes = w.eraserStrokes.map { it.copy(points = it.points.toList()) }
                    )
                },
                activeWallId = room.activeWallId,
                furniture = room.furniture.toList()
            )
        )
    }

    fun pop(): RoomDesignSnapshot? = if (stack.isEmpty()) null else stack.removeLast()

    fun clear() {
        stack.clear()
    }

    companion object {
        const val MAX_UNDO_STEPS = 25
    }
}
