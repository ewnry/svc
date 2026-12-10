package com.kyant.backdrop.backdrops

import androidx.compose.ui.graphics.layer.drawLayer
import android.os.SystemClock
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import com.kyant.backdrop.recordLayer

fun Modifier.layerBackdrop(backdrop: LayerBackdrop, frameIntervalMillis: Long = 0): Modifier =
    this then LayerBackdropElement(backdrop, frameIntervalMillis)

private class LayerBackdropElement(
    val backdrop: LayerBackdrop, val frameIntervalMillis: Long
) : ModifierNodeElement<LayerBackdropNode>() {

    override fun create(): LayerBackdropNode {
        return LayerBackdropNode(backdrop, frameIntervalMillis)
    }

    override fun update(node: LayerBackdropNode) {
        node.backdrop = backdrop
        node.frameIntervalMillis = frameIntervalMillis
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "layerBackdrop"
        properties["backdrop"] = backdrop
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LayerBackdropElement) return false

        if (backdrop != other.backdrop || frameIntervalMillis != other.frameIntervalMillis) return false

        return true
    }

    override fun hashCode(): Int {
        return 31 * backdrop.hashCode() + frameIntervalMillis.hashCode()
    }
}

private class LayerBackdropNode(
    var backdrop: LayerBackdrop, var frameIntervalMillis: Long
) : DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var lastCapture = 0L
    override fun ContentDrawScope.draw() {
        val now = SystemClock.uptimeMillis()
        if (frameIntervalMillis > 0 && lastCapture != 0L && now - lastCapture < frameIntervalMillis) {
            drawContent()
            return
        }
        lastCapture = now
        if (backdrop.capturesContent) {
            recordLayer(backdrop.graphicsLayer) { this@draw.drawContent() }
            drawLayer(backdrop.graphicsLayer)
        } else {
            drawContent()
            recordLayer(backdrop.graphicsLayer) { backdrop.onDraw(this@draw) }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) {
            backdrop.layerCoordinates = coordinates
        }
    }

    override fun onDetach() {
        backdrop.layerCoordinates = null
    }
}
