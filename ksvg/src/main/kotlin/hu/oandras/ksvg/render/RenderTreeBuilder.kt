/*
 *    Copyright 2026 András Oravecz <info@oandras.hu>
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package hu.oandras.ksvg.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.collection.ArrayMap
import androidx.collection.ArraySet
import androidx.collection.FloatList
import androidx.collection.MutableFloatList
import androidx.collection.MutableIntList
import androidx.collection.ScatterSet
import hu.oandras.ksvg.logger.DelegatingLoggerContext
import hu.oandras.ksvg.ExternalFileResolver
import hu.oandras.ksvg.logger.LoggerContext
import hu.oandras.ksvg.PreserveAspectRatio
import hu.oandras.ksvg.RenderOptions
import hu.oandras.ksvg.css.CSSLength
import hu.oandras.ksvg.css.CSSParser
import hu.oandras.ksvg.css.CSSRule
import hu.oandras.ksvg.css.CssUnit
import hu.oandras.ksvg.css.mergeRulesInCascadeOrder
import hu.oandras.ksvg.dom.SVGImpl
import hu.oandras.ksvg.dom.animation.AnimateClipPath
import hu.oandras.ksvg.dom.animation.AnimateColor
import hu.oandras.ksvg.dom.animation.AnimateDashArray
import hu.oandras.ksvg.dom.animation.AnimateFloat
import hu.oandras.ksvg.dom.animation.AnimateMotion
import hu.oandras.ksvg.dom.animation.AnimatePath
import hu.oandras.ksvg.dom.animation.AnimateTransform
import hu.oandras.ksvg.dom.animation.Animation
import hu.oandras.ksvg.dom.animation.CalcMode
import hu.oandras.ksvg.dom.animation.MPath
import hu.oandras.ksvg.dom.animation.TransformType
import hu.oandras.ksvg.dom.core.Box
import hu.oandras.ksvg.dom.core.ClipPath
import hu.oandras.ksvg.dom.core.Conditional
import hu.oandras.ksvg.dom.core.Container
import hu.oandras.ksvg.dom.core.Element
import hu.oandras.ksvg.dom.core.ElementBase
import hu.oandras.ksvg.dom.core.Group
import hu.oandras.ksvg.dom.core.HasTransform
import hu.oandras.ksvg.dom.core.Image
import hu.oandras.ksvg.dom.core.Marker
import hu.oandras.ksvg.dom.core.Mask
import hu.oandras.ksvg.dom.core.NotDirectlyRendered
import hu.oandras.ksvg.dom.core.Pattern
import hu.oandras.ksvg.dom.core.Svg
import hu.oandras.ksvg.dom.core.SvgObject
import hu.oandras.ksvg.dom.core.Switch
import hu.oandras.ksvg.dom.core.Symbol
import hu.oandras.ksvg.dom.core.Use
import hu.oandras.ksvg.dom.filter.ColorInterpolation
import hu.oandras.ksvg.dom.filter.ConvolveMatrixEdgeMode
import hu.oandras.ksvg.dom.filter.FeBlend
import hu.oandras.ksvg.dom.filter.FeColorMatrix
import hu.oandras.ksvg.dom.filter.FeComponentTransfer
import hu.oandras.ksvg.dom.filter.FeComposite
import hu.oandras.ksvg.dom.filter.FeConvolveMatrix
import hu.oandras.ksvg.dom.filter.FeDiffuseLighting
import hu.oandras.ksvg.dom.filter.FeDisplacementMap
import hu.oandras.ksvg.dom.filter.FeDropShadow
import hu.oandras.ksvg.dom.filter.FeFlood
import hu.oandras.ksvg.dom.filter.FeFunc
import hu.oandras.ksvg.dom.filter.FeGaussianBlur
import hu.oandras.ksvg.dom.filter.FeImage
import hu.oandras.ksvg.dom.filter.FeMerge
import hu.oandras.ksvg.dom.filter.FeMergeNode
import hu.oandras.ksvg.dom.filter.FeMorphology
import hu.oandras.ksvg.dom.filter.FeMorphologyOperator
import hu.oandras.ksvg.dom.filter.FeOffset
import hu.oandras.ksvg.dom.filter.FeSpecularLighting
import hu.oandras.ksvg.dom.filter.FeTile
import hu.oandras.ksvg.dom.filter.FeTurbulence
import hu.oandras.ksvg.dom.filter.Filter
import hu.oandras.ksvg.dom.filter.FilterPrimitive
import hu.oandras.ksvg.dom.gradient.Gradient
import hu.oandras.ksvg.dom.gradient.Stop
import hu.oandras.ksvg.dom.shapes.CircleShape
import hu.oandras.ksvg.dom.shapes.EllipseShape
import hu.oandras.ksvg.dom.shapes.LineShape
import hu.oandras.ksvg.dom.shapes.PathShape
import hu.oandras.ksvg.dom.shapes.PolyLineShape
import hu.oandras.ksvg.dom.shapes.PolygonShape
import hu.oandras.ksvg.dom.shapes.RectShape
import hu.oandras.ksvg.dom.shapes.Shape
import hu.oandras.ksvg.dom.style.BasicShape
import hu.oandras.ksvg.dom.style.CSSClipPath
import hu.oandras.ksvg.dom.style.FontStyle
import hu.oandras.ksvg.dom.style.GeometryBox
import hu.oandras.ksvg.dom.style.PaintReference
import hu.oandras.ksvg.dom.style.Style
import hu.oandras.ksvg.dom.style.SvgPaint
import hu.oandras.ksvg.dom.text.LengthAdjust
import hu.oandras.ksvg.dom.text.TRef
import hu.oandras.ksvg.dom.text.TSpan
import hu.oandras.ksvg.dom.text.Text
import hu.oandras.ksvg.dom.text.TextAnchor
import hu.oandras.ksvg.dom.text.TextContainer
import hu.oandras.ksvg.dom.text.TextDirection
import hu.oandras.ksvg.dom.text.TextPath
import hu.oandras.ksvg.dom.text.TextPathSide
import hu.oandras.ksvg.dom.text.TextPositionedContainer
import hu.oandras.ksvg.dom.text.TextSequence
import hu.oandras.ksvg.filtering.LcgRandom
import hu.oandras.ksvg.filtering.SvgPathNoise
import hu.oandras.ksvg.logger.logW
import hu.oandras.ksvg.render.animation.AnimateClipPathNode
import hu.oandras.ksvg.render.animation.AnimateColorNode
import hu.oandras.ksvg.render.animation.AnimateDashArrayNode
import hu.oandras.ksvg.render.animation.AnimateFloatNode
import hu.oandras.ksvg.render.animation.AnimateMotionNode
import hu.oandras.ksvg.render.animation.AnimatePathNode
import hu.oandras.ksvg.render.animation.AnimateTransformNode
import hu.oandras.ksvg.render.animation.AnimationNode
import hu.oandras.ksvg.render.animation.computePacedKeyTimesColor
import hu.oandras.ksvg.render.animation.computePacedKeyTimesDashArray
import hu.oandras.ksvg.render.animation.computePacedKeyTimesFloat
import hu.oandras.ksvg.render.animation.normalizeDashArrays
import hu.oandras.ksvg.render.animation.parseKeySplines
import hu.oandras.ksvg.render.filters.createBlendPaint
import hu.oandras.ksvg.render.filters.createCompositePaint
import hu.oandras.ksvg.render.pool.PoolOwner
import hu.oandras.ksvg.render.pool.withPooledObject
import hu.oandras.ksvg.render.text.TextBoundsCalculator
import hu.oandras.ksvg.render.text.applyTextLength
import hu.oandras.ksvg.render.text.calculateTextBounds
import hu.oandras.ksvg.render.text.calculateTextWidth
import hu.oandras.ksvg.render.text.countTextChars
import hu.oandras.ksvg.render.text.extractRawText
import hu.oandras.ksvg.render.text.getAnchorPosition
import hu.oandras.ksvg.render.text.selectTypefaceAndFontStyling
import hu.oandras.ksvg.render.text.visualOrderForOverride
import hu.oandras.ksvg.utils.alpha
import hu.oandras.ksvg.utils.anyElement
import hu.oandras.ksvg.utils.argb
import hu.oandras.ksvg.utils.blue
import hu.oandras.ksvg.utils.checkForImageDataURL
import hu.oandras.ksvg.utils.clamp
import hu.oandras.ksvg.utils.clamp255
import hu.oandras.ksvg.utils.firstInstanceOrNull
import hu.oandras.ksvg.utils.forEachElement
import hu.oandras.ksvg.utils.green
import hu.oandras.ksvg.utils.mapNotNullElements
import hu.oandras.ksvg.utils.mapToFloatArray
import hu.oandras.ksvg.utils.optimizeReadOnlyList
import hu.oandras.ksvg.utils.red
import hu.oandras.ksvg.utils.takeIfNonZeroOrElse
import hu.oandras.ksvg.utils.textXMLSpaceTransform
import java.util.*
import kotlin.collections.ArrayDeque
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Hard cap on render-tree build recursion depth. Reference cycles through
 * anonymous elements (which carry no id for `buildingIds`) and merely
 * pathological nesting would otherwise end in a StackOverflowError; exceeding
 * the cap treats the element as empty with a warning.
 */
private const val MAX_BUILD_DEPTH = 256

internal class RenderTreeBuilder(
    private val document: SVGImpl,
    override val dPI: Float,
    private val externalFileResolver: ExternalFileResolver?,
    pools: PoolOwner,
    private val logger: LoggerContext,
) : DisplayContext, PoolOwner by pools, DelegatingLoggerContext, LoggerContext by logger {

    // Renders through the document, which is where the per-parse state lives:
    // staying in the chain dedups render-time warnings against the parse-time ones.
    override val delegate: LoggerContext
        get() = logger

    private var state: RendererState = RendererState()
    private val stateStack: ArrayDeque<RendererState> = ArrayDeque()
    private val parentStack: ArrayDeque<Container> = ArrayDeque()

    private val maskNodeCache = ArrayMap<Mask, MaskRenderNode>()
    private val markerNodeCache = ArrayMap<Marker, MarkerRenderNode>()
    private val patternNodeCache = ArrayMap<Pattern, PatternRenderNode>()
    private val filterNodeCache = ArrayMap<Filter, FilterRenderNode>()
    private val clipPathNodeCache = ArrayMap<ClipPath, ClipPathRenderNode>()

    // Tracks element IDs currently being resolved through a reference
    // (<use>/clip-path) so that a cyclic reference (A->B->A) is treated as an
    // empty/missing reference instead of causing unbounded recursion.
    private val buildingIds: ArraySet<String> = ArraySet()

    // Current build() recursion depth; see MAX_BUILD_DEPTH.
    private var buildDepth: Int = 0

    private var ruleMatchContext: CSSParser.RuleMatchContext? = null

    /**
     * Effective CSS cascade for the current build: document rules merged with
     * the `RenderOptions` overlay in specificity order. Never mutates the
     * shared document; the overlay lives only in this build.
     */
    private var effectiveRules: List<CSSRule> = emptyList()

    override val currentFontSize: Float
        get() = state.fillConfig.textSize

    override val currentFontXHeight: Float
        get() = currentFontSize / 2f

    override val effectiveViewPortInUserUnits: Box
        get() {
            val s = state
            return s.viewBox ?: checkNotNull(s.viewPort) { "Viewport is null" }
        }

    fun build(viewPort: Box): RenderNode<*>? {
        val rootObj = document.rootElement ?: return null
        buildingIds.clear()
        buildDepth = 0

        state = RendererState()
        styleBuilderPool.withPooledObject { builder ->
            builder.reset(Style.getDefaultStyle())
            // updateStyle only merges declared values (DEFAULT_STYLE declares
            // nothing), so fresh-state setup comes from the builder.
            applyStateFromBuilder(state, builder, currentFontSize)
            state.style = builder.build()
        }
        state.viewPort = viewPort

        return build(rootObj)
    }

    fun build(renderOptions: RenderOptions): RenderNode<*>? {
        val rootObj = document.rootElement ?: return null
        buildingIds.clear()
        buildDepth = 0

        val css = renderOptions.css
        effectiveRules = if (css != null) {
            ArrayList<CSSRule>(document.cSSRules.size + css.cssRuleSet.rules.size).also { merged ->
                mergeRulesInCascadeOrder(merged, document.cSSRules, css.cssRuleSet.rules)
            }
        } else {
            document.cSSRules
        }

        if (renderOptions.hasTarget()) {
            ruleMatchContext = CSSParser.RuleMatchContext(
                targetElement = document.getElementById(renderOptions.targetId)
            )
        }

        state = RendererState()
        styleBuilderPool.withPooledObject { builder ->
            builder.reset(Style.getDefaultStyle())
            // See build(viewPort) init above.
            applyStateFromBuilder(state, builder, currentFontSize)
            state.style = builder.build()
        }

        val node = run {
            val overrides = resolveRootViewOverrides(document, renderOptions as RenderOptionsImpl) ?: return null
            val viewBox: Box? = overrides.viewBoxOverride
            val preserveAspectRatio: PreserveAspectRatio? = overrides.parOverride

            var viewPort = renderOptions.viewPort!!
            // The established (external) viewport is decisive. Root width/height only refine it
            // when expressed relative to that viewport (percentages); absolute lengths belong to
            // the document's own coordinate space and must not shrink the container - matching the
            // standard embedding model (and rsvg/browser behavior) where the outer size wins.
            rootObj.width?.let {
                if (it.unit == CssUnit.percent) {
                    viewPort = viewPort.copy(width = it.floatValueInContext(viewPort.width))
                }
            }
            rootObj.height?.let {
                if (it.unit == CssUnit.percent) {
                    viewPort = viewPort.copy(height = it.floatValueInContext(viewPort.height))
                }
            }
            state.viewPort = viewPort

            statePush()
            checkXMLSpaceAttribute(rootObj)
            val n = buildSvg(
                obj = rootObj,
                viewBoxOverride = viewBox,
                preserveAspectRatioOverride = preserveAspectRatio,
                effectiveViewport = viewPort
            )
            if (n != null) {
                n.hasAnimationsInSubtree = n.computeHasAnimations()
                n.hasFilterInSubtree = n.hasFilters()
                n.subtreeContainsBlendMode = n.computeSubtreeContainsBlendMode()
            }
            statePop()
            n
        }

        return node
    }

    private fun build(obj: SvgObject): RenderNode<*>? {
        if (obj is NotDirectlyRendered) return null
        if (obj is Conditional && !displayConditional(obj)) return null

        // Break cyclic references (e.g., <use>/<g> A->B->A). A referenced element is
        // re-entered while still being built only via such a cycle, so treating its
        // re-entry as empty/missing matches the spec and avoids unbounded recursion.
        val id = (obj as? ElementBase)?.id
        if (id != null && !buildingIds.add(id)) {
            logW("KSVG") { "Cyclic reference detected for id '$id'; treating as empty" }
            return null
        }
        if (buildDepth >= MAX_BUILD_DEPTH) {
            logW("KSVG") { "Maximum build depth exceeded; treating element as empty" }
            if (id != null) buildingIds.remove(id)
            return null
        }
        buildDepth++
        try {
            // A DOM element may be referenced by several <use> instances; its cached
            // bounding box must be recomputed fresh for each build instead of
            // accumulating stale values across instances (docs/SVG-SUPPORT.md, <use>).
            (obj as? Element)?.boundingBox = null
            statePush()
            checkXMLSpaceAttribute(obj)

            val node = when (obj) {
                is Svg -> buildSvg(obj)
                is Use -> buildUse(obj)
                is Switch -> buildSwitch(obj)
                is Group -> buildGroup(obj)
                is Image -> buildImage(obj)
                is PathShape -> buildPath(obj)
                is Shape -> buildGraphicsPathNode(obj)
                is Text -> buildText(obj)
                else -> null
            }

            // Per SVG 1.1, a clip-path or mask property that references a missing or
            // non-matching element is an error: the element must not be rendered.
            var hideInvalidReference = false
            if (node != null && obj is ElementBase) {
                val state = state
                state.style.filter?.let {
                    val filter = document.resolveIRI(it) as? Filter
                    if (filter != null) {
                        node.filterNode = buildFilter(filter)
                    }
                }
                val clipPathRef = state.style.clipPath
                if (clipPathRef != null) {
                    when (clipPathRef) {
                        is CSSClipPath.UrlClip -> {
                            val clipPath = document.resolveIRI(clipPathRef.iri) as? ClipPath
                            if (clipPath != null) {
                                node.clipPathNode = buildClipPath(clipPath)
                            } else {
                                logW("KSVG") { "Clip-path reference '${clipPathRef.iri}' is missing or invalid; hiding element" }
                                hideInvalidReference = true
                            }
                        }

                        is CSSClipPath.ShapeClip -> {
                            node.clipShape = resolveShapeClip(clipPathRef.shape, resolveGeometryBox(clipPathRef.refBox, node))
                        }

                        is CSSClipPath.NoClip -> {}
                    }
                }
                val maskRef = state.style.mask
                if (maskRef != null) {
                    val mask = document.resolveIRI(maskRef) as? Mask
                    val maskNode = mask?.let { maskIri -> buildMask(maskIri) }
                    if (maskNode != null) {
                        node.maskNode = maskNode
                    } else {
                        logW("KSVG") { "Mask reference '$maskRef' is missing or invalid; hiding element" }
                        hideInvalidReference = true
                    }
                }

                if (obj is Shape) {
                    state.style.markerStart?.let {
                        (document.resolveIRI(it) as? Marker)?.let { m ->
                            node.markerStartNode = buildMarker(m)
                        }
                    }
                    state.style.markerMid?.let {
                        (document.resolveIRI(it) as? Marker)?.let { m ->
                            node.markerMidNode = buildMarker(m)
                        }
                    }
                    state.style.markerEnd?.let {
                        (document.resolveIRI(it) as? Marker)?.let { m ->
                            node.markerEndNode = buildMarker(m)
                        }
                    }
                }

                resolvePatternReference(state.style.fill as? PaintReference)?.let { p ->
                    node.fillPatternNode = p
                }
                resolvePatternReference(state.style.stroke as? PaintReference)?.let { p ->
                    node.strokePatternNode = p
                }
                node.fillPaintRef = resolvePaint(state.style.fill)
                node.strokePaintRef = resolvePaint(state.style.stroke)

                obj.animations?.let { animations ->
                    node.animationNodes = animations.mapNotNullElements {
                        buildAnimationNode(it)
                    }
                }
                node.hasAnimationsInSubtree = node.computeHasAnimations()
                node.hasFilterInSubtree = node.hasFilters()
                node.subtreeContainsBlendMode = node.computeSubtreeContainsBlendMode()
            }

            statePop()
            return if (hideInvalidReference) null else node
        } finally {
            buildDepth--
            if (id != null) buildingIds.remove(id)
        }
    }

    private fun resolvePatternReference(obj: PaintReference?): PatternRenderNode? {
        val ref = obj ?: return null
        val p = document.resolveIRI(ref.href) as? Pattern ?: return null
        return buildPattern(p)
    }

    private fun resolveNodePaints(node: RenderNode<*>) {
        node.fillPaintRef = resolvePaint(state.style.fill)
        node.strokePaintRef = resolvePaint(state.style.stroke)
    }

    private fun resolvePaint(paint: SvgPaint?): ResolvedPaint? {
        val resolved = resolvePaintReference(document, paint) ?: return null
        if (resolved is ResolvedPaint.Linear || resolved is ResolvedPaint.Radial) {
            populateGradientAnimations(resolved)
        }
        return resolved
    }

    private fun populateGradientAnimations(resolved: ResolvedPaint) {
        when (resolved) {
            is ResolvedPaint.Linear -> {
                resolved.ancestorAnimationNodes = buildAncestorAnimationNodes(resolved.gradient)
                resolved.stopNodes = buildStopNodes(resolved.gradient)
            }

            is ResolvedPaint.Radial -> {
                resolved.ancestorAnimationNodes = buildAncestorAnimationNodes(resolved.gradient)
                resolved.stopNodes = buildStopNodes(resolved.gradient)
            }

            else -> {}
        }
    }

    private fun buildAncestorAnimationNodes(obj: SvgObject): List<List<AnimationNode>>? {
        // Fast path: chains usually have no animations at all — one walk and
        // zero lists. (The result must stay position-aligned with the ancestor
        // chain — the renderer indexes it with ancestors[i] — so animated-only
        // filtering is not an option.) The same walk also counts ancestors
        // for the result capacity below, so no separate chain list is needed.
        var current: SvgObject? = obj
        var ancestorCount = 0
        var anyAnimated = false
        while (current != null) {
            if (current is ElementBase) {
                ancestorCount++
                if (!anyAnimated && current.animations != null) {
                    anyAnimated = true
                }
            }
            current = current.parent
        }

        if (!anyAnimated) {
            return null
        }

        val result = ArrayList<List<AnimationNode>>(ancestorCount)
        current = obj
        while (current != null) {
            if (current is ElementBase) {
                result.add(0, current.animations?.mapNotNullElements { buildAnimationNode(it) }.orEmpty())
            }
            current = current.parent
        }
        return result.optimizeReadOnlyList()
    }

    private fun buildStopNodes(gradient: Gradient): List<StopRenderNode> {
        val children = gradient.getChildren()
        val result = ArrayList<StopRenderNode>(children.size)
        children.forEachElement { child ->
            if (child is Stop) {
                result.add(StopRenderNode(child).also { node ->
                    node.animationNodes = child.animations?.mapNotNullElements { buildAnimationNode(it) }
                })
            }
        }
        return result.optimizeReadOnlyList()
    }

    /** Normalized 0→1 ramp for base-relative SMIL to-only / by-only animation. */
    private fun rampFloatList(): MutableFloatList {
        val list = MutableFloatList(2)
        list.add(0f)
        list.add(1f)
        return list
    }

    /** Frozen single-value list for discrete to-only / by-only animation. */
    private fun frozenFloatList(v: Float): MutableFloatList {
        val list = MutableFloatList(2)
        list.add(v)
        list.add(v)
        return list
    }

    /**
     * Identity keyframe for one `animateTransform` type, with pivot taken from
     * [ref] for rotate. `to`-only / `by`-only animations resolve as delta ramps
     * (identity → target) because the renderer composes animation transforms
     * onto the base (`preConcat` in `updateAnimations`) — the same way
     * from/to values already behave (see `animateTransformFreezesAtEnd`).
     */
    private fun identityTransformValues(type: TransformType, ref: FloatList): FloatArray {
        return when (type) {
            TransformType.translate -> floatArrayOf(0f, 0f)
            TransformType.scale -> floatArrayOf(1f, 1f)
            TransformType.rotate -> floatArrayOf(
                0f,
                if (ref.size > 1) ref[1] else 0f,
                if (ref.size > 2) ref[2] else 0f
            )

            TransformType.skewX, TransformType.skewY -> floatArrayOf(0f)
        }
    }

    private fun buildAnimationNode(animation: Animation): AnimationNode? {
        if (!animation.isValid()) return null

        return when (animation) {
            is AnimateMotion -> {
                var pathDef = animation.path
                if (pathDef == null) {
                    val mpath = animation.getChildren().firstInstanceOrNull<MPath>()
                    val href = mpath?.href
                    if (href != null) {
                        val refId = if (href.startsWith('#')) {
                            href.substring(1)
                        } else {
                            href
                        }

                        val refElement = animation.document.getElementById(refId)
                        if (refElement is PathShape) {
                            pathDef = refElement.d
                        }
                    }
                }

                val path = if (pathDef != null) {
                    pathConverter.convertDefinitionInto(pathDef, Path())
                } else {
                    null
                }

                AnimateMotionNode(
                    sourceElement = animation,
                    path = path,
                    rotate = animation.rotate,
                    keyPoints = animation.keyPoints,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) {
                        parseKeySplines(animation.keySplines)
                    } else {
                        null
                    },
                    pacedKeyTimes = null
                )
            }

            is AnimateTransform -> {
                val stride = when (animation.transformType) {
                    TransformType.translate -> 2
                    TransformType.scale -> 2
                    TransformType.rotate -> 3
                    TransformType.skewX, TransformType.skewY -> 1
                }
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    val byVal = animation.by
                    val discrete = animation.calcMode == CalcMode.discrete
                    when {
                        fromVal != null && toVal != null -> {
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(fromVal[i])
                            for (i in 0 until stride) list.add(toVal[i])
                            list
                        }

                        fromVal != null && byVal != null -> {
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(fromVal[i])
                            for (i in 0 until stride) {
                                val acc = if (animation.transformType == TransformType.rotate && i > 0) {
                                    fromVal[i] // cx, cy not accumulated
                                } else {
                                    fromVal[i] + byVal[i]
                                }
                                list.add(acc)
                            }
                            list
                        }

                        toVal != null && !discrete -> {
                            val identity = identityTransformValues(animation.transformType, toVal)
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(identity[i])
                            for (i in 0 until stride) list.add(toVal[i])
                            list
                        }

                        byVal != null && !discrete -> {
                            val identity = identityTransformValues(animation.transformType, byVal)
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(identity[i])
                            for (i in 0 until stride) {
                                // Scale composes multiplicatively: 1 → 1+by.
                                val b = byVal[i]
                                list.add(if (animation.transformType == TransformType.scale) identity[i] + b else b)
                            }
                            list
                        }

                        toVal != null -> {
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(toVal[i])
                            for (i in 0 until stride) list.add(toVal[i])
                            list
                        }

                        byVal != null -> {
                            val list = MutableFloatList(stride * 2)
                            for (i in 0 until stride) list.add(byVal[i])
                            for (i in 0 until stride) list.add(byVal[i])
                            list
                        }

                        else -> null
                    }
                } ?: return null

                AnimateTransformNode(
                    sourceElement = animation,
                    transformType = animation.transformType,
                    stride = stride,
                    effectiveValues = effectiveValues,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    pacedKeyTimes = if (animation.calcMode == CalcMode.paced && animation.keyTimes == null) computePacedKeyTimesDashArray(
                        effectiveValues,
                        stride
                    ) else null
                )
            }

            is AnimateFloat -> {
                var baseRelative = false
                var endValue = 0f
                var byValue: Float = Float.NaN
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    val byVal = animation.by
                    // SMIL to-only / by-only resolve against the base value at apply
                    // time (see AnimateFloatNode.baseRelative). Discrete to-only
                    // stays frozen at `to` (this also keeps <set> semantics, which
                    // forces discrete mode); discrete by-only freezes at base + by.
                    val discrete = animation.calcMode == CalcMode.discrete
                    when {
                        !fromVal.isNaN() && !toVal.isNaN() -> {
                            val list = MutableFloatList(2)
                            list.add(fromVal)
                            list.add(toVal)
                            list
                        }

                        !fromVal.isNaN() && !byVal.isNaN() -> {
                            val list = MutableFloatList(2)
                            list.add(fromVal)
                            list.add(fromVal + byVal)
                            list
                        }

                        !byVal.isNaN() && !discrete -> {
                            baseRelative = true
                            byValue = byVal
                            rampFloatList()
                        }

                        !byVal.isNaN() -> {
                            baseRelative = true
                            byValue = byVal
                            frozenFloatList(byVal)
                        }

                        !toVal.isNaN() && !discrete -> {
                            baseRelative = true
                            endValue = toVal
                            rampFloatList()
                        }

                        !toVal.isNaN() -> {
                            frozenFloatList(toVal)
                        }

                        else -> null
                    }
                } ?: return null

                AnimateFloatNode(
                    sourceElement = animation,
                    effectiveValues = effectiveValues,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    pacedKeyTimes = if (animation.calcMode == CalcMode.paced && animation.keyTimes == null) computePacedKeyTimesFloat(
                        effectiveValues
                    ) else null,
                    baseRelative = baseRelative,
                    endValue = endValue,
                    byValue = byValue
                )
            }

            is AnimatePath -> {
                var baseRelative = false
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    when {
                        fromVal != null && toVal != null -> listOf(fromVal, toVal)
                        // to-only interpolates base→to at apply time (the
                        // float/color baseRelative pattern); discrete freezes
                        // at `to`. AnimatePath has no `by` by design.
                        toVal != null && animation.calcMode != CalcMode.discrete -> {
                            baseRelative = true
                            listOf(toVal, toVal)
                        }

                        toVal != null -> listOf(toVal, toVal)
                        else -> null
                    }
                } ?: return null

                AnimatePathNode(
                    sourceElement = animation,
                    effectiveValues = effectiveValues,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    baseRelative = baseRelative,
                )
            }

            is AnimateClipPath -> {
                var baseRelative = false
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    when {
                        fromVal != null && toVal != null -> listOf(fromVal, toVal)
                        // to-only interpolates base→to at apply time (the
                        // path baseRelative pattern); discrete freezes
                        // at `to`. AnimateClipPath has no `by` by design.
                        toVal != null && animation.calcMode != CalcMode.discrete -> {
                            baseRelative = true
                            listOf(toVal, toVal)
                        }

                        toVal != null -> listOf(toVal, toVal)
                        else -> null
                    }
                } ?: return null

                AnimateClipPathNode(
                    sourceElement = animation,
                    effectiveValues = effectiveValues,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    baseRelative = baseRelative,
                )
            }

            is AnimateColor -> {
                var baseRelative = false
                var endValue = 0
                var byValue: Int? = null
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    val byVal = animation.by
                    // SMIL to-only / by-only resolve against the base color at apply
                    // time (see AnimateColorNode.baseRelative). Discrete to-only
                    // stays frozen at `to` (this also keeps <set> semantics).
                    val discrete = animation.calcMode == CalcMode.discrete
                    when {
                        fromVal != null && toVal != null -> {
                            val list = MutableIntList(2)
                            list.add(fromVal)
                            list.add(toVal)
                            list
                        }

                        fromVal != null && byVal != null -> {
                            val list = MutableIntList(2)
                            list.add(fromVal)
                            list.add(
                                argb(
                                    clamp255(fromVal.alpha + byVal.alpha),
                                    clamp255(fromVal.red + byVal.red),
                                    clamp255(fromVal.green + byVal.green),
                                    clamp255(fromVal.blue + byVal.blue)
                                )
                            )
                            list
                        }

                        byVal != null && !discrete -> {
                            baseRelative = true
                            byValue = byVal
                            val list = MutableIntList(2)
                            list.add(byVal)
                            list.add(byVal)
                            list
                        }

                        toVal != null && !discrete -> {
                            baseRelative = true
                            endValue = toVal
                            val list = MutableIntList(2)
                            list.add(toVal)
                            list.add(toVal)
                            list
                        }

                        toVal != null -> {
                            val list = MutableIntList(2)
                            list.add(toVal)
                            list.add(toVal)
                            list
                        }

                        else -> null
                    }
                } ?: return null

                AnimateColorNode(
                    sourceElement = animation,
                    effectiveValues = effectiveValues,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    pacedKeyTimes = if (animation.calcMode == CalcMode.paced && animation.keyTimes == null && !baseRelative) computePacedKeyTimesColor(
                        effectiveValues
                    ) else null,
                    baseRelative = baseRelative,
                    endValue = endValue,
                    byValue = byValue
                )
            }

            is AnimateDashArray -> {
                var animationStride = 0
                var baseRelative = false
                var baseRelativeIsBy = false
                val effectiveValues = animation.values ?: run {
                    val fromVal = animation.from
                    val toVal = animation.to
                    val byVal = animation.by
                    val discrete = animation.calcMode == CalcMode.discrete
                    when {
                        fromVal != null && toVal != null -> {
                            val keyframes = listOf(fromVal, toVal)
                            val [s, normalized] = normalizeDashArrays(keyframes)
                            animationStride = s
                            normalized
                        }

                        fromVal != null && byVal != null -> {
                            val result = FloatArray(fromVal.size)
                            for (i in fromVal.indices) {
                                result[i] = fromVal[i] + byVal[i]
                            }
                            val keyframes = listOf(fromVal, result)
                            val [s, normalized] = normalizeDashArrays(keyframes)
                            animationStride = s
                            normalized
                        }

                        // SMIL to-only / by-only resolve against the base dash
                        // at apply time (the float/color baseRelative pattern).
                        // Discrete stays frozen (p = 1 at apply time).
                        byVal != null -> {
                            baseRelative = true
                            baseRelativeIsBy = true
                            val keyframes = listOf(byVal, byVal)
                            val [s, normalized] = normalizeDashArrays(keyframes)
                            animationStride = s
                            normalized
                        }

                        toVal != null && !discrete -> {
                            baseRelative = true
                            val keyframes = listOf(toVal, toVal)
                            val [s, normalized] = normalizeDashArrays(keyframes)
                            animationStride = s
                            normalized
                        }

                        toVal != null -> {
                            val keyframes = listOf(toVal, toVal)
                            val [s, normalized] = normalizeDashArrays(keyframes)
                            animationStride = s
                            normalized
                        }

                        else -> null
                    }
                } ?: return null

                val effectiveStride = if (animation.values != null) animation.stride else animationStride
                AnimateDashArrayNode(
                    sourceElement = animation,
                    effectiveValues = effectiveValues,
                    stride = effectiveStride,
                    parsedKeySplines = if (animation.calcMode == CalcMode.spline) parseKeySplines(animation.keySplines) else null,
                    pacedKeyTimes = if (animation.calcMode == CalcMode.paced && animation.keyTimes == null) computePacedKeyTimesDashArray(
                        effectiveValues,
                        effectiveStride
                    ) else null,
                    baseRelative = baseRelative,
                    baseRelativeIsBy = baseRelativeIsBy,
                )
            }
        }
    }

    private fun buildSvg(
        obj: Svg,
        viewBoxOverride: Box? = null,
        preserveAspectRatioOverride: PreserveAspectRatio? = null,
        effectiveViewport: Box? = null
    ): GroupRenderNode<Svg>? {
        // For the root <svg> the established (external) viewport is decisive; nested <svg>
        // elements still establish their own viewport from their x/y/width/height.
        val viewPort = effectiveViewport ?: makeViewPort(obj.x, obj.y, obj.width, obj.height)
        updateStyleForElement(state, obj)

        if (!display()) return null

        val oldViewPort = state.viewPort
        val oldViewBox = state.viewBox

        state.viewPort = viewPort

        val transform = Matrix()
        val viewBox = viewBoxOverride ?: obj.viewBox
        val positioning = preserveAspectRatioOverride ?: obj.preserveAspectRatio ?: PreserveAspectRatio.LETTERBOX

        if (viewBox != null) {
            calculateViewBoxTransform(viewPort, viewBox, positioning, transform)
            state.viewBox = viewBox
        } else {
            transform.preTranslate(viewPort.minX, viewPort.minY)
            state.viewBox = null
        }

        val children = buildChildren(obj)
        val node = GroupRenderNode(obj, children)
        if (effectiveViewport == null) {
            // Nested <svg>: remember the length sources so RenderScene can
            // resolve this viewport when the drawable bounds change.
            node.viewportSpec = ViewportSpec(obj.x, obj.y, obj.width, obj.height)
        }
        // node.viewPort / node.viewBoxTransform are owned by RenderScene.applyViewport.
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox
        updateParentBoundingBox(obj)

        state.viewPort = oldViewPort
        state.viewBox = oldViewBox

        return node
    }

    private fun buildSymbol(
        obj: Symbol,
        useWidth: CSSLength? = null,
        useHeight: CSSLength? = null
    ): GroupRenderNode<Symbol>? {
        // Symbol behaves like a nested <svg> element.
        // It defines a new viewport.
        val viewPort = makeViewPort(null, null, useWidth, useHeight)

        updateStyleForElement(state, obj)
        if (!display()) return null

        val oldViewPort = state.viewPort
        val oldViewBox = state.viewBox

        state.viewPort = viewPort

        val transform = Matrix()
        val viewBox = obj.viewBox
        val positioning = obj.preserveAspectRatio ?: PreserveAspectRatio.LETTERBOX

        if (viewBox != null) {
            calculateViewBoxTransform(viewPort, viewBox, positioning, transform)
            state.viewBox = viewBox
        } else {
            state.viewBox = null
        }

        val children = buildChildren(obj)
        val node = GroupRenderNode(obj, children)
        node.viewportSpec = ViewportSpec(null, null, useWidth, useHeight)
        // SVG2 symbol refX/refY: the reference point (post-viewBox coords)
        // lands on the use x/y, i.e., content shifts by -ref in viewport units.
        // Unspecified means no adjustment (unlike an explicit zero). Applied as
        // node.transform so it composes after viewBoxTransform at render time
        // (renderGroupNode concats transform first, viewBoxTransform second).
        val symbolRefX = obj.refX
        val symbolRefY = obj.refY
        if (symbolRefX != null || symbolRefY != null) {
            val vb = obj.viewBox
            val maxX = vb?.width ?: viewPort.width
            val maxY = vb?.height ?: viewPort.height
            val dx = -(symbolRefX?.floatValueInContext(maxX) ?: 0f)
            val dy = -(symbolRefY?.floatValueInContext(maxY) ?: 0f)
            if (dx != 0f || dy != 0f) {
                node.transform = Matrix().apply { preTranslate(dx, dy) }
                node.animationBaseTransform = node.transform?.copy()
            }
        }
        // node.viewPort / node.viewBoxTransform are owned by RenderScene.applyViewport.
        node.renderState.apply(state)
        updateParentBoundingBox(obj)
        node.boundingBox = obj.boundingBox

        state.viewPort = oldViewPort
        state.viewBox = oldViewBox

        return node
    }

    private fun buildGroup(obj: Group): GroupRenderNode<Group>? {
        updateStyleForElement(state, obj)
        if (!display()) return null

        val children = buildChildren(obj)
        val node = GroupRenderNode(obj, children)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox
        updateParentBoundingBox(obj)
        return node
    }

    private fun buildSwitch(obj: Switch): SwitchRenderNode? {
        updateStyleForElement(state, obj)
        if (!display()) return null

        var selectedChild: RenderNode<*>? = null

        val children = obj.getChildren()
        for (i in children.indices) {
            val child = children[i]
            val condObj = child as? Conditional ?: continue

            if (!displayConditional(condObj)) {
                continue
            }

            // All checks passed! Build this one element and exit
            selectedChild = build(child)
            break
        }

        val node = SwitchRenderNode(obj, selectedChild)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox
        updateParentBoundingBox(obj)
        return node
    }

    private fun isRequiredFormatsSupported(
        reqFormats: ScatterSet<String>,
        externalFileResolver: ExternalFileResolver?
    ): Boolean {
        if (reqFormats.isEmpty() || externalFileResolver == null) {
            return true
        }
        // Build-time only; DOM stores these as ScatterSet, whose inline
        // forEach walks the table without an Iterator.
        reqFormats.forEach {
            if (externalFileResolver.isFormatSupported(it)) {
                return true
            }
        }
        return false
    }

    private fun isRequiredFontsSupported(reqFonts: ScatterSet<String>): Boolean {
        if (reqFonts.isEmpty()) {
            return true
        }
        if (externalFileResolver == null) {
            return false
        }
        reqFonts.forEach { fontName ->
            val style = state.style
            if (externalFileResolver.resolveFont(
                    fontFamily = fontName,
                    fontWeight = if (style.fontWeight.isNaN()) 400f else style.fontWeight,
                    fontStyle = (style.fontStyle ?: FontStyle.normal).toString(),
                    fontStretch = style.fontWidth
                ) == null
            ) {
                return false
            }
        }
        return true
    }

    private fun displayConditional(condObj: Conditional): Boolean {
        // We don't support extensions
        if (condObj.requiredExtensions != null) {
            return false
        }

        // Check language. systemLanguage is existential (any match passes), so an
        // empty list matches nothing and fails; requiredFeatures below is universal
        // (vacuous truth on empty). The asymmetry is per-spec, not a bug.
        val deviceLanguage = Locale.getDefault().language
        val sysLang = condObj.systemLanguage
        if (sysLang != null && (sysLang.isEmpty() || !sysLang.contains(deviceLanguage))) {
            return false
        }

        // Check features
        val reqFeat = condObj.requiredFeatures
        if (reqFeat != null) {
            if (!isSupportedFeatures(reqFeat)) {
                return false
            }
        }

        // Check formats (MIME types)
        val reqFormats = condObj.requiredFormats
        if (reqFormats != null) {
            if (!isRequiredFormatsSupported(reqFormats, externalFileResolver)) {
                return false
            }
        }

        // Check fonts
        val reqFonts = condObj.requiredFonts
        if (reqFonts != null) {
            if (!isRequiredFontsSupported(reqFonts)) {
                return false
            }
        }

        return true
    }

    /**
     * Builds a directly referenced viewport element (`<symbol>`/`<svg>` from `<use>`)
     * under the cycle guard. These bypass `build()` (and its guard), so an anonymous
     * inner `<use>` would otherwise recurse without a bound: the guard
     * keys on the *referenced* element's id instead.
     */
    private inline fun <T> buildGuarded(ref: Element, build: () -> T): T? {
        val id = (ref as? ElementBase)?.id
        if (id != null && !buildingIds.add(id)) {
            logW("KSVG") { "Cyclic reference detected for id '$id'; treating as empty" }
            return null
        }
        try {
            return build()
        } finally {
            if (id != null) buildingIds.remove(id)
        }
    }

    /**
     * Id-keyed re-entry guard for builders that bypass `build()` (and its guard):
     * a builder re-entered for the same id while still on the stack is a reference
     * cycle, so the inner reference is treated as empty. The id is always released,
     * including on early exits — use a labeled `return@withCycleGuard` (or fall
     * through to the last expression) inside [build], never a bare `return`.
     */
    private inline fun <T> withCycleGuard(id: String?, label: String, build: () -> T): T? {
        if (id != null && !buildingIds.add(id)) {
            logW("KSVG") { "Cyclic $label reference detected for id '$id'; treating as empty" }
            return null
        }
        try {
            return build()
        } finally {
            if (id != null) buildingIds.remove(id)
        }
    }

    /**
     * Cycle-guarded cache lookup for referenceable defs (mask/marker/pattern/
     * filter/clip-path): cache hit returns immediately, a miss builds once and
     * only non-null results are stored. Use a labeled
     * `return@cachedOrBuild` (or fall through to the last expression) inside
     * [build], never a bare `return`.
     */
    private inline fun <K : Any, V : Any> cachedOrBuild(
        cache: ArrayMap<K, V>,
        key: K,
        id: String?,
        label: String,
        build: () -> V?,
    ): V? {
        return withCycleGuard(id, label) {
            cache[key]?.let { return@withCycleGuard it }
            build()?.also { cache[key] = it }
        }
    }

    private fun buildUse(obj: Use): GroupRenderNode<Use>? {
        updateStyleForElement(state, obj)
        if (!display()) return null

        val ref = document.resolveIRI(obj.href) as? Element ?: return null

        // <use> x/y appends outside the (origin-wrapped) transform attribute.
        val transform = effectiveTransform(obj) ?: Matrix()
        val x = obj.x?.floatValueXInContext() ?: 0f
        val y = obj.y?.floatValueYInContext() ?: 0f
        transform.preTranslate(x, y)

        parentPush(obj)
        val refNode = when (ref) {
            is Symbol -> buildGuarded(ref) { buildSymbol(ref, obj.width, obj.height) }
            is Svg -> buildGuarded(ref) {
                buildSvg(
                    obj = ref,
                    effectiveViewport = makeViewPort(
                        x = null,
                        y = null,
                        width = obj.width,
                        height = obj.height
                    )
                )
            }

            else -> build(ref)
        }

        if (refNode != null) {
            refNode.hasAnimationsInSubtree = refNode.computeHasAnimations()
            refNode.hasFilterInSubtree = refNode.hasFilters()
            refNode.subtreeContainsBlendMode = refNode.computeSubtreeContainsBlendMode()
        }

        // Built reference: propagate with its effective (origin-wrapped)
        // transform. On build failure (returns null below) fall back to the
        // raw transform, exactly like before.
        ref.boundingBox?.let {
            updateParentBoundingBox(ref, refNode?.transform ?: (ref as? HasTransform)?.getTransform())
        }
        parentPop()

        if (refNode == null) return null

        val node = GroupRenderNode(obj, listOf(refNode))
        node.transform = transform
        node.animationBaseTransform = transform.copy()
        node.renderState.apply(state)
        // The referenced element establishes its own viewport (<symbol>/<svg>);
        // its viewBox transform is re-resolved by RenderScene.applyViewport after
        // this build, so don't cache a display list of its (initially unscaled)
        // pixels here.
        if (refNode is GroupRenderNode<*> && refNode.viewportSpec != null) {
            node.disableDisplayListCache = true
        }
        // Pass the full <use> transform (attribute + x/y) so the parent's
        // bounding box is computed in world space. The node's own boundingBox
        // stays in local space, matching how withNodeDisplayList records its
        // content (a fresh recording canvas ignores the outer transform).
        updateParentBoundingBox(obj, transform)
        node.boundingBox = obj.boundingBox
        return node
    }

    private fun buildChildren(obj: Container): List<RenderNode<*>> {
        parentPush(obj)
        val children = obj.getChildren().mapNotNullElements(::build)
        parentPop()
        return children
    }

    private fun buildPath(obj: PathShape): PathRenderNode? {
        updateStyleForElement(state, obj)
        if (!display() || !visible()) return null

        val pathDefinition = obj.d ?: return null
        val path = pathConverter.convertDefinitionInto(pathDefinition, Path())

        if (obj.boundingBox == null) {
            obj.boundingBox = calculatePathBounds(path, null)
        }
        updateParentBoundingBox(obj)

        val style = state.style
        // Marker geometry is needed only when the path actually references a
        // marker. Calculating it unconditionally allocates one MarkerVector per
        // path segment, even for the overwhelmingly common markerless case.
        val markers = if (style.markerStart != null || style.markerMid != null || style.markerEnd != null) {
            MarkerPositionCalculator(obj.d).markers
        } else {
            null
        }
        val node = PathRenderNode(obj, path, markers)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox
        return node
    }

    private fun buildGraphicsPathNode(obj: Shape): PathRenderNode? {
        updateStyleForElement(state, obj)
        if (!display() || !visible()) return null

        val path = Path()
        updatePathAndBoundingBoxForGraphicsElement(obj, path)
        updateParentBoundingBox(obj)

        val node = PathRenderNode(obj, path)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox
        return node
    }

    private fun updatePathAndBoundingBoxForGraphicsElement(
        obj: Shape,
        outPath: Path,
    ): Boolean {
        return updatePathAndBoundingBoxForGraphicsElement(obj, outPath, state.style)
    }

    private fun updatePathAndBoundingBoxForGraphicsElement(
        obj: Shape,
        outPath: Path,
        style: Style,
    ): Boolean {
        return when (obj) {
            is RectShape -> updatePathAndBoundingBox(obj, outPath, null, style)
            is CircleShape -> updatePathAndBoundingBox(obj, outPath, null, style)
            is EllipseShape -> updatePathAndBoundingBox(obj, outPath, null, style)
            is LineShape -> updatePathAndBoundingBox(obj, outPath, null)
            is PolyLineShape -> updatePathAndBoundingBox(obj, outPath, null)
            is PathShape -> updatePathAndBoundingBox(obj, outPath, null)
        }
    }

    private fun buildImage(obj: Image): ImageRenderNode? {
        updateStyleForElement(state, obj)
        if (!display() || !visible()) return null

        val x = obj.x?.floatValueXInContext() ?: 0f
        val y = obj.y?.floatValueYInContext() ?: 0f
        val w = obj.width?.floatValueXInContext() ?: 0f
        val h = obj.height?.floatValueYInContext() ?: 0f

        val imageBox = Box(x, y, w, h)
        obj.boundingBox = imageBox
        updateParentBoundingBox(obj)

        val href = obj.href
        var image: Bitmap? = null
        var imageNaturalSize: Box? = null

        if (href != null) {
            image = checkForImageDataURL(href)
            if (image == null && externalFileResolver != null) {
                image = externalFileResolver.resolveImage(href, obj.xmlBase)
            }

            if (image != null) {
                imageNaturalSize = Box(
                    minX = 0f,
                    minY = 0f,
                    width = image.width.toFloat(),
                    height = image.height.toFloat()
                )
            } else {
                // Only base64 data: URLs decode in-house; anything else needs the
                // app's resolver, else the image stays transparent. Truncated href:
                // data URIs can carry megabytes of payload.
                logW("KSVG") { "Could not resolve image href='${href.take(120)}'; rendering transparent" }
            }
        }

        val node = ImageRenderNode(obj, imageBox, image, imageNaturalSize)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = imageBox
        return node
    }

    private fun buildText(obj: Text): TextRenderNode? {
        updateStyleForElement(state, obj)
        if (!display()) return null

        state.selectTypefaceAndFontStyling(externalFileResolver)

        // Get the first coordinate pair from the lists in the x and y properties.
        var x = obj.x?.firstOrNull()?.floatValueXInContext() ?: 0f
        val y = obj.y?.firstOrNull()?.floatValueYInContext() ?: 0f
        val dx = obj.dx?.firstOrNull()?.floatValueXInContext() ?: 0f
        val dy = obj.dy?.firstOrNull()?.floatValueYInContext() ?: 0f

        val children = buildTextChildren(obj)

        // Handle text alignment
        val anchor = state.getAnchorPosition()
        if (anchor != TextAnchor.Start) {
            val textWidth = calculateTextWidth(children, state)
            x -= if (anchor == TextAnchor.Middle) {
                textWidth / 2
            } else {
                textWidth // 'End' (right justify)
            }
        }

        if (obj.boundingBox == null) {
            val proc = TextBoundsCalculator().apply {
                this.x = x
                this.y = y
            }
            // Text-level textLength widens the measured bounds like the draw path.
            val textLength = effectiveTextLength(obj)
            proc.applyTextLength(
                textLength = textLength,
                scaleGlyphs = scaleGlyphs(obj),
                naturalWidth = calculateTextWidth(children, state),
                charCount = countTextChars(children)
            )
            // Measurement only: TextBoundsCalculator never draws, so a throwaway canvas is fine (build time, not hot path).
            calculateTextBounds(canvas = Canvas(), children = children, proc = proc, parentState = state)
            obj.boundingBox = Box(proc.boundingBox)
        }

        val node = TextRenderNode(obj, x, y, dx, dy, obj.rotate?.copyOf(), effectiveTextLength(obj), scaleGlyphs(obj), children)
        assignTransform(node, obj)
        node.renderState.apply(state)
        node.boundingBox = obj.boundingBox

        updateParentBoundingBox(obj)
        return node
    }

    private fun buildTextChildren(parent: TextContainer): List<TextNode> {
        val parentChildren = parent.getChildren()
        val children = ArrayList<TextNode>(parentChildren.size)
        val lastIndex = parentChildren.lastIndex
        for (i in 0..lastIndex) {
            when (val child = parentChildren[i]) {
                is TextSequence -> {
                    val transformedText = textXMLSpaceTransform(
                        text = child.text,
                        isFirstChild = i == 0,
                        isLastChild = i == lastIndex,
                        spacePreserve = state.spacePreserve
                    )
                    // Scoped unicode-bidi override (G12 middle ground):
                    // reorder the chunk into visual order at build time so
                    // the single drawText call needs no platform reordering.
                    // Skipped under explicit per-character positioning (x/y/
                    // dx/dy would need spec-ambiguous position mapping) and
                    // for chunks the reorder declines (see
                    // `visualOrderForOverride`).
                    val override = state.style.unicodeBidi
                    val visualText =
                        if (override?.isOverride == true && !hasExplicitPositioning(parent)) {
                            visualOrderForOverride(
                                transformedText,
                                baseRtl = state.style.direction == TextDirection.RTL
                            )
                        } else {
                            null
                        }
                    children.add(TextSequenceNode(visualText ?: transformedText))
                }

                is TSpan -> buildTSpan(child)?.let { children.add(it) }
                is TextPath -> buildTextPath(child)?.let { children.add(it) }
                is TRef -> buildTRef(child)?.let { children.add(it) }
            }
        }
        return children.optimizeReadOnlyList()
    }

    /**
     * Build-time `textLength` resolution (user units, like x/y lists).
     * Both lengthAdjust modes resolve the target here; the mode travels in
     * [scaleGlyphs] (spacingAndGlyphs scales glyphs, spacing only advances).
     */
    private fun effectiveTextLength(obj: TextPositionedContainer): Float {
        return obj.textLength?.floatValueXInContext() ?: Float.NaN
    }

    private fun scaleGlyphs(obj: TextPositionedContainer): Boolean {
        return obj.lengthAdjust == LengthAdjust.spacingAndGlyphs && obj.textLength != null
    }

    private fun buildTSpan(obj: TSpan): TSpanRenderNode? {        statePush()
        updateStyleForElement(state, obj)
        if (!display()) {
            statePop()
            return null
        }
        state.selectTypefaceAndFontStyling(externalFileResolver)

        val x = obj.x?.mapToFloatArray { it.floatValueXInContext() }
        val y = obj.y?.mapToFloatArray { it.floatValueYInContext() }
        val dx = obj.dx?.mapToFloatArray { it.floatValueXInContext() }
        val dy = obj.dy?.mapToFloatArray { it.floatValueYInContext() }
        val rotate = obj.rotate?.copyOf()

        val children = buildTextChildren(obj)

        // If x was specified on tspan, then we need to recalculate the alignment
        if (x != null && x.isNotEmpty()) {
            val anchor = state.getAnchorPosition()
            if (anchor != TextAnchor.Start) {
                val textWidth = calculateTextWidth(children, state)
                val offset = if (anchor == TextAnchor.Middle) {
                    textWidth / 2
                } else {
                    textWidth // 'End' (right justify)
                }
                x[0] -= offset
            }
        }

        val node = TSpanRenderNode(obj, x, y, dx, dy, rotate, effectiveTextLength(obj), scaleGlyphs(obj), children)
        node.renderState.apply(state)
        resolveNodePaints(node)

        statePop()
        return node
    }

    private fun buildTextPath(obj: TextPath): TextPathRenderNode? {
        statePush()
        updateStyleForElement(state, obj)
        if (!display()) {
            statePop()
            return null
        }
        state.selectTypefaceAndFontStyling(externalFileResolver)

        val pathObj = obj.document.resolveIRI(obj.href)
        if (pathObj !is Shape) {
            statePop()
            return null
        }

        val p = getPathFromElement(pathObj)
        if (p == null) {
            statePop()
            return null
        }

        val path = Path(p)
        (pathObj as? HasTransform)?.getTransform()?.let { path.transform(it) }
        val measure = PathMeasure(path, false)
        val startOffset = obj.startOffset?.floatValueInContext(measure.length) ?: 0f

        val children = buildTextChildren(obj)
        val node = TextPathRenderNode(obj, path, startOffset, obj.side == TextPathSide.right, children)
        node.renderState.apply(state)
        resolveNodePaints(node)
        statePop()
        return node
    }

    private fun buildTRef(obj: TRef): TRefRenderNode? {
        statePush()
        updateStyleForElement(state, obj)
        if (!display()) {
            statePop()
            return null
        }
        state.selectTypefaceAndFontStyling(externalFileResolver)
        val ref = obj.document.resolveIRI(obj.href)
        if (ref is TextContainer) {
            val str = StringBuilder()
            extractRawText(ref, str, state.spacePreserve)

            val x = obj.x?.mapToFloatArray { it.floatValueXInContext() }
            val y = obj.y?.mapToFloatArray { it.floatValueYInContext() }
            val dx = obj.dx?.mapToFloatArray { it.floatValueXInContext() }
            val dy = obj.dy?.mapToFloatArray { it.floatValueYInContext() }
            val rotate = obj.rotate?.copyOf()

            val node = TRefRenderNode(
                sourceElement = obj,
                text = str.toString(),
                x = x,
                y = y,
                dx = dx,
                dy = dy,
                rotate = rotate,
                textLength = effectiveTextLength(obj),
                scaleGlyphs = scaleGlyphs(obj)
            )
            node.renderState.apply(state)
            resolveNodePaints(node)
            statePop()
            return node
        }
        statePop()
        return null
    }

    private fun getPathFromElement(obj: Shape): Path? {
        // The referenced shape's OWN computed style decides geometry CSS:
        // state.style here belongs to the referencing element (e.g., textPath)
        // and must not leak its geometry declarations into the shape.
        // The transient builder comes from the pool: building the shape style
        // must not allocate a throwaway Style.Builder per referenced shape.
        val shapeStyle = styleBuilderPool.withPooledObject { shapeBuilder ->
            shapeBuilder.reset(state.style)
            updateStyleForElement(state, shapeBuilder, obj)
            shapeBuilder.build()
        }
        val path = Path()
        return when (obj) {
            is PathShape -> {
                if (updatePathAndBoundingBoxForGraphicsElement(obj, path)) {
                    path
                } else {
                    null
                }
            }

            is RectShape -> {
                updatePathAndBoundingBoxForGraphicsElement(obj, path, shapeStyle)
                path
            }

            is CircleShape -> {
                updatePathAndBoundingBoxForGraphicsElement(obj, path, shapeStyle)
                path
            }

            is EllipseShape -> {
                updatePathAndBoundingBoxForGraphicsElement(obj, path, shapeStyle)
                path
            }

            is LineShape -> {
                updatePathAndBoundingBoxForGraphicsElement(obj, path)
                path
            }

            is PolyLineShape -> {
                if (updatePathAndBoundingBoxForGraphicsElement(obj, path)) {
                    path
                } else {
                    null
                }
            }
        }
    }

    private fun statePush() {
        val newState = RendererState()
        newState.apply(state)
        stateStack.push(state)
        state = newState
    }

    private fun statePop() {
        state = stateStack.pop()
    }

    private fun parentPush(obj: Container) {
        parentStack.push(obj)
    }

    private fun parentPop() {
        parentStack.pop()
    }

    /**
     * Snapshots the reference box for a CSS basic-shape `clip-path`.
     * `FILL_BOX` is the node's own bounding box; `VIEW_BOX` (and the
     * `border-box` mapping) is the current viewport; `STROKE_BOX` falls back
     * to the fill box when no stroke extent is available (documented
     * approximation).
     */
    private fun resolveGeometryBox(refBox: GeometryBox, node: RenderNode<*>): Box {
        val fillBox = node.boundingBox
        return when (refBox) {
            GeometryBox.FILL_BOX -> fillBox ?: state.viewPort ?: Box._1X1
            GeometryBox.STROKE_BOX -> fillBox ?: state.viewPort ?: Box._1X1
            GeometryBox.VIEW_BOX -> state.viewPort ?: fillBox ?: Box._1X1
        }
    }

    /**
     * Builds the render-time form of a CSS basic-shape `clip-path`. `path()`
     * data is converted to an immutable android [Path] once here so the render
     * loop (and animated rebuilds) stay allocation-free.
     */
    private fun resolveShapeClip(shape: BasicShape, refBox: Box): ResolvedShapeClip {
        val clipPath = (shape as? BasicShape.Path)?.let { pathShape ->
            val path = pathConverter.convertDefinitionInto(pathShape.path, Path())
            // `path()` data is written in the referencing element's own user
            // space, whose origin is the reference box corner - the same
            // origin every other basic shape resolves against.
            if (refBox.minX != 0f || refBox.minY != 0f) {
                val translate = Matrix()
                translate.setTranslate(refBox.minX, refBox.minY)
                path.transform(translate)
            }
            path
        }
        return ResolvedShapeClip(shape, refBox, clipPath)
    }

    private fun buildClipPath(clipPath: ClipPath): ClipPathRenderNode? {
        return cachedOrBuild(clipPathNodeCache, clipPath, clipPath.id, "clip-path") {
            val oldState = state
            val oldStateStack = stateStack.toList()
            stateStack.clear()

            state = findInheritFromAncestorState(clipPath)
            if (clipPath.clipPathUnitsAreUser == false) {
                state.viewBox = null
                state.viewPort = Box._1X1
            }

            val children = buildChildren(clipPath)
            val node = ClipPathRenderNode(clipPath, children)
            node.renderState.apply(state)

            state.style.clipPath?.let {
                val nestedIri = (it as? CSSClipPath.UrlClip)?.iri
                val nestedClipPath = nestedIri?.let { iri -> document.resolveIRI(iri) as? ClipPath }
                if (nestedClipPath != null && nestedClipPath !== clipPath) {
                    node.clipPathNode = buildClipPath(nestedClipPath)
                }
            }

            state = oldState
            stateStack.clear()
            stateStack.addAll(oldStateStack)

            node
        }
    }

    private fun buildMask(mask: Mask): MaskRenderNode? {
        return cachedOrBuild(maskNodeCache, mask, mask.id, "mask") {
            val oldState = state
            val oldStateStack = stateStack.toList()
            stateStack.clear()

            state = findInheritFromAncestorState(mask)
            // The 'opacity', 'filter' and 'display' properties do not apply to the 'mask' element" (sect 14.4)
            if (state.style.opacity != 1f) {
                state.style = state.style.copy(opacity = 1f)
            }

            val children = buildChildren(mask)
            val node = MaskRenderNode(mask, children)
            node.renderState.apply(state)

            state = oldState
            stateStack.clear()
            stateStack.addAll(oldStateStack)

            node
        }
    }

    private val tempAncestors = ArrayList<ElementBase>()
    // Reused stylesheet-match scratch for updateStyleForElement (see there).
    private val matchScratch: ArrayList<Style> = ArrayList()
    // Reused path-conversion scratch state for a single build. The builder is
    // single-threaded, so these need no synchronization; every retained path
    // still gets its own freshly allocated android Path.
    private val pathConverter = PathConverter()
    private val pathMeasure = PathMeasure()
    private fun findInheritFromAncestorState(obj: SvgObject): RendererState {
        val newState = RendererState()
        // Pooled scratch (see updateStyleForElement above): completes before the
        // ancestor-walk pool block below, so nesting depth stays one.
        styleBuilderPool.withPooledObject { builder ->
            builder.reset(Style.getDefaultStyle())
            // updateStyle only merges declared values (DEFAULT_STYLE declares
            // nothing), so fresh-state setup comes from the builder.
            applyStateFromBuilder(newState, builder, currentFontSize)
            newState.style = document.internStyle(builder.build())
        }
        newState.viewPort = state.viewPort
        newState.viewBox = state.viewBox

        var current: SvgObject? = obj

        val ancestors = tempAncestors
        while (current != null) {
            if (current is ElementBase) {
                ancestors.add(0, current)
            }
            current = current.parent
        }

        styleBuilderPool.withPooledObject { inheritBuilder ->
            inheritBuilder.reset(newState.style)
            ancestors.forEachElement { ancestor ->
                updateStyleForElement(newState, inheritBuilder, ancestor)
            }
            newState.style = document.internStyle(inheritBuilder.build())
        }
        ancestors.clear()

        return newState
    }

    private fun buildMarker(marker: Marker): MarkerRenderNode? {
        return cachedOrBuild(markerNodeCache, marker, marker.id, "marker") {
            val oldState = state
            val oldStateStack = stateStack.toList()
            stateStack.clear()

            state = findInheritFromAncestorState(marker)

            val children = buildChildren(marker)
            val node = MarkerRenderNode(marker, children)
            node.renderState.apply(state)

            state = oldState
            stateStack.clear()
            stateStack.addAll(oldStateStack)

            node
        }
    }

    private fun buildPattern(pattern: Pattern): PatternRenderNode? {
        return cachedOrBuild(patternNodeCache, pattern, pattern.id, "pattern") {
            pattern.href?.let {
                fillInChainedPatternFields(pattern, it)
            }

            val oldState = state
            val oldStateStack = stateStack.toList()
            stateStack.clear()

            state = findInheritFromAncestorState(pattern)
            if (state.style.overflow != false) {
                state.style = state.style.copy(overflow = false) // By default, patterns do not overflow
            }

            val children = buildChildren(pattern)
            val node = PatternRenderNode(pattern, children)
            node.renderState.apply(state)

            val viewBox = pattern.viewBox
            val tileWidth = viewBox?.width
                ?: if (pattern.patternContentUnitsAreUser != false) {
                    pattern.width?.floatValueXInContext() ?: 0f
                } else {
                    1f
                }
            val tileHeight = viewBox?.height
                ?: if (pattern.patternContentUnitsAreUser != false) {
                    pattern.height?.floatValueYInContext() ?: 0f
                } else {
                    1f
                }

            if (tileWidth > 0f && tileHeight > 0f) {
                var contentBox: Box? = null
                children.forEachElement {
                    it.boundingBox?.let { childBox ->
                        contentBox = contentBox?.union(childBox) ?: childBox
                    }
                }
                if (contentBox != null) {
                    node.hasOverflow = contentBox.minX < -0.01f || contentBox.minY < -0.01f ||
                            contentBox.maxX() > tileWidth + 0.01f || contentBox.maxY() > tileHeight + 0.01f
                }
            }

            node.hasAnimations = pattern.animations?.isNotEmpty() == true ||
                    children.anyElement { it.hasAnimations() }

            node.hasTextContent = children.anyElement { it.containsText() }

            // Pattern tile content is stamped once per tile under a different canvas
            // transform, but the display-list cache key (contentVersion + paints) knows
            // nothing about the tile position, so per-tile captures would be unsound.
            // Disable caching for the whole pattern subtree; direct drawing is always
            // correct. Note this also touches nodes shared with non-pattern uses
            // (markers, <use> targets) — those only lose caching, never correctness.
            children.forEachElement { it.disableSubtreeDisplayListCache() }

            state = oldState
            stateStack.clear()
            stateStack.addAll(oldStateStack)

            node
        }
    }

    private fun RenderNode<*>.containsText(): Boolean = when (this) {
        is KSVGTextContainerRenderNode<*> -> true
        is GroupRenderNode<*> -> children.anyElement { it.containsText() }
        is PatternRenderNode -> children.anyElement { it.containsText() }
        is SwitchRenderNode -> selectedChild?.containsText() == true
        else -> false
    }

    private fun RenderNode<*>.disableSubtreeDisplayListCache() {
        disableDisplayListCache = true
        when (this) {
            is GroupRenderNode<*> -> children.forEachElement { it.disableSubtreeDisplayListCache() }
            is PatternRenderNode -> children.forEachElement { it.disableSubtreeDisplayListCache() }
            is SwitchRenderNode -> selectedChild?.disableSubtreeDisplayListCache()
            is KSVGTextContainerRenderNode<*> ->
                children.forEachElement { (it as? RenderNode<*>)?.disableSubtreeDisplayListCache() }

            else -> {}
        }
    }

    private fun fillInChainedPatternFields(pattern: Pattern, href: String) {
        fillInChainedPatternFields(pattern, href, ArraySet<Pattern>().also { it.add(pattern) })
    }

    private fun fillInChainedPatternFields(pattern: Pattern, href: String, visited: ArraySet<Pattern>) {
        // Locate the referenced object
        val ref = pattern.document.resolveIRI(href) ?: return
        if (ref !is Pattern) {
            return
        }
        // Only self-references were guarded; longer chains (A→B→C→B) recursed
        // forever since `pattern` stays fixed. Any revisit ends the chain.
        if (!visited.add(ref)) {
            return
        }

        val pRef: Pattern = ref

        if (pattern.patternUnitsAreUser == null) {
            pattern.patternUnitsAreUser = pRef.patternUnitsAreUser
        }

        if (pattern.patternContentUnitsAreUser == null) {
            pattern.patternContentUnitsAreUser = pRef.patternContentUnitsAreUser
        }

        if (pattern.patternTransform == null) {
            pattern.patternTransform = pRef.patternTransform
        }

        if (pattern.x == null) {
            pattern.x = pRef.x
        }

        if (pattern.y == null) {
            pattern.y = pRef.y
        }

        if (pattern.width == null) {
            pattern.width = pRef.width
        }

        if (pattern.height == null) {
            pattern.height = pRef.height
        }

        // attributes from superclasses
        if (pattern.childCount() == 0) {
            pattern.addAll(pRef.getChildren())
        }

        if (pattern.viewBox == null) {
            pattern.viewBox = pRef.viewBox
        }

        if (pattern.preserveAspectRatio == null) {
            pattern.preserveAspectRatio = pRef.preserveAspectRatio
        }

        val nextHref = pRef.href
        if (nextHref != null) {
            fillInChainedPatternFields(pattern, nextHref, visited)
        }
    }

    private fun buildFilter(filter: Filter): FilterRenderNode? {
        return cachedOrBuild(filterNodeCache, filter, filter.id, "filter") {
            val oldState = state
            val oldStateStack = stateStack.toList()
            stateStack.clear()

            // Filter state initialization if needed
            // For now just keep current state

            val primitives = filter.getChildren().mapNotNullElements { child ->
                if (child is FilterPrimitive) {
                    buildFilterPrimitive(child)
                } else {
                    null
                }
            }

            val node = FilterRenderNode(filter, primitives)
            if (node.usesBackgroundImage || node.usesBackgroundAlpha) {
                // Build-time, once per cached filter: the software backend
                // resolves both inputs to transparent (no backdrop capture
                // yet), so warn instead of silently misrendering.
                logW("KSVG") { "Filter '${filter.id}' uses BackgroundImage/BackgroundAlpha, which resolve to transparent (backdrop capture not implemented yet)" }
            }
            node.renderState.apply(state)
            val filterMode = filter.style?.colorInterpolationFilters
                ?.takeIf { it != ColorInterpolation.UNSPECIFIED }
                ?: filter.baseStyle?.colorInterpolationFilters
                    ?.takeIf { it != ColorInterpolation.UNSPECIFIED }
                ?: state.style.colorInterpolationFilters
                    .takeIf { it != ColorInterpolation.UNSPECIFIED }
                ?: ColorInterpolation.LINEAR_RGB
            node.colorInterpolationFilters = filterMode
            primitives.forEachElement { primitive ->
                val source = primitive.sourceElement
                primitive.colorInterpolationFilters = source.style?.colorInterpolationFilters
                    ?.takeIf { it != ColorInterpolation.UNSPECIFIED }
                    ?: source.baseStyle?.colorInterpolationFilters
                        ?.takeIf { it != ColorInterpolation.UNSPECIFIED }
                            ?: filterMode
            }

            state = oldState
            stateStack.clear()
            stateStack.addAll(oldStateStack)

            node
        }
    }

    private fun buildFilterPrimitive(primitive: FilterPrimitive): FilterPrimitiveRenderNode<*> {
        val node = when (primitive) {
            is FeGaussianBlur -> FeGaussianBlurRenderNode(
                sourceElement = primitive,
                stdDeviationX = primitive.stdDeviationX,
                stdDeviationY = primitive.stdDeviationY,
                edgeMode = primitive.edgeMode
            )

            is FeColorMatrix -> FeColorMatrixRenderNode(
                sourceElement = primitive,
                type = primitive.type,
                values = primitive.values
            )

            is FeOffset -> FeOffsetRenderNode(
                sourceElement = primitive,
                dx = primitive.dx?.floatValueInContext() ?: 0f,
                dy = primitive.dy?.floatValueInContext() ?: 0f
            )

            is FeConvolveMatrix -> {
                val orderX = max(primitive.orderX, 1)
                val orderY = max(primitive.orderY, 1)
                val kernel = primitive.kernelMatrix
                val divisor = primitive.divisor.takeIfNonZeroOrElse {
                    kernel?.sum()?.takeIfNonZeroOrElse { 1f } ?: 1f
                }
                FeConvolveMatrixRenderNode(
                    sourceElement = primitive,
                    orderX = orderX,
                    orderY = orderY,
                    kernel = kernel,
                    targetX = clamp(primitive.targetX ?: (orderX / 2), 0, orderX - 1),
                    targetY = clamp(primitive.targetY ?: (orderY / 2), 0, orderY - 1),
                    divisor = divisor,
                    bias = primitive.bias,
                    preserveAlpha = primitive.preserveAlpha,
                    edgeMode = primitive.edgeMode,
                    kernelUnitLengthX = primitive.kernelUnitLengthX,
                    kernelUnitLengthY = primitive.kernelUnitLengthY,
                )
            }

            is FeMorphology -> FeMorphologyRenderNode(
                sourceElement = primitive,
                erode = primitive.operator == FeMorphologyOperator.erode
            )

            is FeComponentTransfer -> FeComponentTransferRenderNode(
                sourceElement = primitive,
                transferFunctions = run {
                    var r: FeFunc? = null
                    var g: FeFunc? = null
                    var b: FeFunc? = null
                    var a: FeFunc? = null
                    primitive.getChildren().forEachElement { child ->
                        if (child is FeFunc) {
                            when (child.channel) {
                                FeFunc.Channel.R -> r = child
                                FeFunc.Channel.G -> g = child
                                FeFunc.Channel.B -> b = child
                                FeFunc.Channel.A -> a = child
                            }
                        }
                    }
                    ComponentTransferFunctions(r, g, b, a)
                },
            )

            is FeComposite -> FeCompositeRenderNode(
                primitive,
                paint = createCompositePaint(primitive.operator),
            )

            is FeTurbulence -> FeTurbulenceRenderNode(
                primitive,
                generators = run {
                    val lcg = LcgRandom(if (primitive.seed <= 0) 1 else primitive.seed.toInt())
                    val permutation = IntArray(SvgPathNoise.LATTICE_SIZE)
                    // Gradients are drawn per channel (in order) by the SvgPathNoise
                    // constructors sharing `lcg`; only afterward is the single lattice
                    // permutation built/shuffled — matching the librsvg draw order so the
                    // output is byte-identical to the reference implementation.
                    val generators = Array(4) { SvgPathNoise(lcg, permutation) }
                    SvgPathNoise.buildPermutation(lcg, permutation)
                    generators
                },
            )

            is FeDisplacementMap -> FeDisplacementMapRenderNode(primitive)
            is FeDiffuseLighting -> FeDiffuseLightingRenderNode(primitive)
            is FeSpecularLighting -> FeSpecularLightingRenderNode(primitive)
            is FeMerge -> {
                val mergeNodes = primitive.getChildren().let { children ->
                    val mergeNodes = ArrayList<String?>(children.size)
                    children.forEachElement { child ->
                        if (child is FeMergeNode) {
                            mergeNodes.add(child.`in`)
                        }
                    }
                    mergeNodes.optimizeReadOnlyList()
                }
                FeMergeRenderNode(primitive, mergeNodes)
            }

            is FeImage -> {
                val href = primitive.href
                val image = href?.let {
                    checkForImageDataURL(it) ?: externalFileResolver?.resolveImage(it, primitive.xmlBase)
                }
                // `feImage` may reference another element in the document by id
                // (e.g., `href="#source"`); in that case we build the referenced
                // node and render it instead of an external/raster image.
                val referencedNode = if (href != null && href.startsWith("#")) {
                    document.getElementById(href.substring(1))?.let { build(it) }
                } else {
                    null
                }
                if (image == null && referencedNode == null) {
                    logW("FeImageFilter") { String.format("Could not locate image '%s'", href) }
                }
                FeImageRenderNode(sourceElement = primitive, image = image, referencedNode = referencedNode)
            }

            is FeFlood -> FeFloodRenderNode(primitive)
            is FeBlend -> FeBlendRenderNode(
                sourceElement = primitive,
                mode = primitive.mode,
                in2 = primitive.in2,
                paint = createBlendPaint(primitive.mode),
            )

            is FeTile -> FeTileRenderNode(primitive)
            is FeDropShadow -> {
                val bp = ElementBase.BaseParams(
                    id = primitive.id,
                    document = primitive.document,
                    parent = primitive.parent,
                    spacePreserve = primitive.spacePreserve,
                    baseStyle = primitive.baseStyle,
                    style = primitive.style,
                    classNames = primitive.classNames,
                    // Synthetic nodes are never selector-matched and nothing
                    // reads their raw attributes; don't retain the map.
                    attributes = null,
                    xmlBase = primitive.xmlBase,
                )
                val cb = primitive.conditionalBundle
                val blurNode = FeGaussianBlurRenderNode(
                    sourceElement = FeGaussianBlur(
                        baseParams = bp,
                        conditionalBundle = cb,
                        x = null,
                        y = null,
                        width = null,
                        height = null,
                        result = null,
                        `in` = null,
                        stdDeviationX = primitive.stdDeviationX,
                        stdDeviationY = primitive.stdDeviationY,
                        edgeMode = ConvolveMatrixEdgeMode.none,
                    ),
                    stdDeviationX = primitive.stdDeviationX,
                    stdDeviationY = primitive.stdDeviationY,
                    edgeMode = ConvolveMatrixEdgeMode.none,
                )
                val offsetNode = FeOffsetRenderNode(
                    sourceElement = FeOffset(
                        baseParams = bp,
                        conditionalBundle = cb,
                        x = null,
                        y = null,
                        width = null,
                        height = null,
                        result = null,
                        `in` = null,
                        dx = primitive.dx,
                        dy = primitive.dy,
                    ),
                    dx = primitive.dx?.floatValueXInContext() ?: 0f,
                    dy = primitive.dy?.floatValueYInContext() ?: 0f,
                )
                FeDropShadowRenderNode(
                    sourceElement = primitive,
                    blurNode = blurNode,
                    offsetNode = offsetNode,
                )
            }

            else -> GenericFilterPrimitiveRenderNode(primitive)
        }

        // Every primitive type carries its <animate> children (previously only
        // feFlood did — other primitives' animations were silently dropped).
        node.animationNodes = primitive.animations?.mapNotNullElements {
            buildAnimationNode(it)
        }.orEmpty()

        return node
    }

    /**
     * The element's `transform` with CSS `transform-origin` applied.
     * Percentages resolve against the `transform-box` reference box
     * (`view-box` = current viewport, the initial; `fill-box` = own
     * bounding box, complete here since children are already built;
     * `stroke-box` falls back to fill, like the clip-path reference
     * boxes). Null origin (or no transform) keeps the legacy plain copy,
     * so unspecified documents render bit-identically.
     *
     * Callers must run after `updateStyleForElement(state, obj)` with the
     * element's own state current (true at every `node.transform` site:
     * each element builds in a pushed state popped only on return).
     */
    private fun effectiveTransform(obj: ElementBase): Matrix? {
        val base = (obj as? HasTransform)?.getTransform() ?: return null
        val origin = state.style.transformOrigin ?: return base.copy()
        val refBox = when (state.style.transformBox ?: GeometryBox.VIEW_BOX) {
            GeometryBox.FILL_BOX -> (obj as? Element)?.boundingBox ?: state.viewPort ?: Box._1X1
            GeometryBox.STROKE_BOX -> (obj as? Element)?.boundingBox ?: state.viewPort ?: Box._1X1
            GeometryBox.VIEW_BOX -> state.viewPort ?: (obj as? Element)?.boundingBox ?: Box._1X1
        }
        val m = Matrix()
        m.set(base)
        applyTransformOrigin(m, origin, refBox, matrixPool)
        return m
    }

    /**
     * Assigns the origin-wrapped transform and snapshots it as the
     * animation base: animated frames recompose from the base
     * (AnimationRenderer), so static and animated frames agree. The copy
     * is build-time only and unused when the subtree has no animations.
     */
    private fun assignTransform(node: RenderNode<*>, obj: ElementBase) {
        node.transform = effectiveTransform(obj)
        node.animationBaseTransform = node.transform?.copy()
    }

    private fun updateStyleForElement(state: RendererState, obj: ElementBase) {
        // Derive the stroke-dash scaling implied by a declared `pathLength` so that
        // RendererState.updateStrokeDash can honor it. Scale = actualLength / pathLength.
        state.dashLengthScale = computePathLengthScale(obj)

        // Pooled scratch, NOT obj.styleBuilder: that lazy per-element builder would
        // materialize (and retain its lastBuilt Style) for every element, while a
        // shared build-time scratch is sequential-safe here. Render-time paths
        // keep the per-element scratch (see SvgObjectImpl.styleBuilder).
        styleBuilderPool.withPooledObject { builder ->
            builder.reset(state.style)
            updateStyleForElement(state, builder, obj)
            state.style = document.internStyle(builder.build())
            applyAntiAliasHint(state, builder, obj)
        }
    }

    private fun computePathLengthScale(obj: ElementBase): Float {
        // SVG2 allows pathLength on shapes, not just <path>. Lengths resolve in the
        // build-time viewport context (percent geometry + later resizes can stale
        // the scale the same way other precomputed geometry stales; the common
        // absolute-geometry case stays exact).
        val declared: Float = when (obj) {
            is PathShape -> obj.pathLength
            is RectShape -> obj.pathLength
            is CircleShape -> obj.pathLength
            is EllipseShape -> obj.pathLength
            is LineShape -> obj.pathLength
            is PolyLineShape -> obj.pathLength
            else -> Float.NaN
        }

        // Without a declared pathLength the scale is 1 by definition: skip the
        // actual-length measurement entirely, in particular the temporary Path
        // conversion + PathMeasure pair for <path> elements.
        if (declared.isNaN() || declared <= 0f) return 1f

        val actualLength = when (obj) {
            is PathShape -> {
                val d = obj.d ?: return 1f
                pathPool.withPooledObject { tmp ->
                    pathConverter.convertDefinitionInto(d, tmp)
                    pathMeasure.setPath(tmp, false)
                    pathMeasure.length
                }
            }

            is RectShape -> {
                val w = obj.width?.floatValueXInContext() ?: return 1f
                val h = obj.height?.floatValueYInContext() ?: return 1f
                val rx = obj.rx?.floatValueXInContext() ?: 0f
                val ry = obj.ry?.floatValueYInContext() ?: 0f
                val r = minOf(rx.coerceAtLeast(0f), ry.coerceAtLeast(0f))
                    .coerceAtMost(w / 2f)
                    .coerceAtMost(h / 2f)
                2f * (w + h - 4f * r) + (2f * PI.toFloat() * r)
            }

            is CircleShape -> {
                val r = obj.r?.floatValueInContext() ?: return 1f
                2f * PI.toFloat() * r
            }

            is EllipseShape -> {
                val rx = obj.rx?.floatValueXInContext() ?: return 1f
                val ry = obj.ry?.floatValueYInContext() ?: return 1f
                // Ramanujan's second approximation (dash scaling only needs it close).
                (PI * (3f * (rx + ry) - sqrt((3f * rx + ry) * (rx + 3f * ry)))).toFloat()
            }

            is LineShape -> {
                val x1 = obj.x1?.floatValueXInContext() ?: 0f
                val y1 = obj.y1?.floatValueYInContext() ?: 0f
                val x2 = obj.x2?.floatValueXInContext() ?: 0f
                val y2 = obj.y2?.floatValueYInContext() ?: 0f
                hypot(x2 - x1, y2 - y1)
            }

            is PolyLineShape -> {
                val points = obj.points ?: return 1f
                var length = 0f
                var i = 2
                while (i + 1 < points.size) {
                    length += hypot(points[i] - points[i - 2], points[i + 1] - points[i - 1])
                    i += 2
                }
                if (obj is PolygonShape && points.size >= 4) {
                    length += hypot(points[0] - points[i - 2], points[1] - points[i - 1])
                }
                length
            }

            else -> return 1f
        }

        if (actualLength <= 0f) return 1f
        return actualLength / declared
    }

    private fun updateStyleForElement(state: RendererState, builder: Style.Builder, obj: ElementBase) {
        val isRootSVG = obj.parent == null

        // Pass 1: resolve which properties' winning declaration is a CSS-wide keyword
        // (inherit/unset/initial/revert) so lower-priority concrete values lose to them.
        // Most documents carry no stylesheet rules at all: skip the match list
        // entirely instead of allocating an empty ArrayList per element.
        // Otherwise, the per-element list is the shared scratch (non-reentrant use
        // only, like tempAncestors: filled, consumed and cleared here before any
        // child build that could reenter this function).
        val matchingRules: List<Style> = if (effectiveRules.isEmpty()) {
            emptyList()
        } else {
            matchScratch.also { matched ->
                matched.clear()
                effectiveRules.forEachElement { rule ->
                    if (CSSParser.ruleMatch(ruleMatchContext, rule.selector, obj)) {
                        matched.add(rule.style)
                    }
                }
            }
        }
        val cssWideOverrides = resolveCssWideKeywordMask(obj.baseStyle, matchingRules, obj.style)

        builder.resetNonInheritingProperties(isRootSVG, cssWideOverrides)

        // Pass 2: apply tiers in ascending priority; suppressedFlags hides concrete
        // declarations that lost to a CSS-wide keyword or to '!important'.
        fun apply(source: Style?, importantOnly: Boolean) {
            // The canonical empty style specifies nothing: no flags to merge,
            // no properties to copy, and its suppressedFlags dance is a no-op.
            if (source == null || source === Style.EMPTY) return
            source.suppressedFlags = cssWideOverrides or
                    if (importantOnly) source.importantFlags.inv() else source.importantFlags
            updateStyle(state, builder, source)
            source.suppressedFlags = 0L
        }
        apply(obj.baseStyle, false)
        matchingRules.forEachElement { apply(it, false) }
        apply(obj.style, false)
        matchingRules.forEachElement { apply(it, true) }
        apply(obj.style, true)

        // CSS white-space (computed above, own or inherited) beats
        // `xml:space`: map to the preserve flag consumed by text extraction.
        // Unspecified everywhere keeps the `xml:space` chain value set by
        // checkXMLSpaceAttribute.
        builder.whiteSpace?.let { state.spacePreserve = it.preservesSpaces }

        // Note: we don't apply animations during tree building,
        // they will be applied later using updateAnimations()
    }

    /*
    * Updates the global style state with the style defined by the current object.
    * Will also update the current paints etc. where appropriate.
    */
    private fun updateStyle(state: RendererState, builder: Style.Builder, sourceStyle: Style) {
        // Resolve relative weights here as well: selectTypefaceAndFontStyling runs at
        // build time, so the raw lighter/bolder sentinels would otherwise leak into
        // variable-font axes and external resolvers.
        val resolvedFontWeight = if (sourceStyle.isSpecified(Style.SPECIFIED_FONT_WEIGHT)) {
            resolveRelativeFontWeight(sourceStyle.fontWeight, builder.fontWeight)
        } else {
            Float.NaN
        }
        updateStyle(state, builder, sourceStyle, this.currentFontSize, resolvedFontWeight)
    }

    private fun makeViewPort(
        x: CSSLength?,
        y: CSSLength?,
        width: CSSLength?,
        height: CSSLength?
    ): Box {
        // Shared implementation lives next to calculateViewBoxTransform.
        return makeViewportInContext(x, y, width, height)
    }

    private fun updateParentBoundingBox(obj: Element, transformOverride: Matrix? = null) {
        if (obj.parent == null) return
        var boundingBox = obj.boundingBox ?: return

        if (parentStack.isEmpty()) return

        // Transform bounding box to parent space (origin-wrapped: the box
        // must follow the final rendered position, not the raw attribute).
        (transformOverride ?: effectiveTransform(obj))?.let { matrix ->
            rectFPool.withPooledObject { rect ->
                rect.set(
                    boundingBox.minX,
                    boundingBox.minY,
                    boundingBox.maxX(),
                    boundingBox.maxY()
                )
                matrix.mapRect(rect)
                boundingBox = boundingBox.copy(
                    minX = rect.left,
                    minY = rect.top,
                    width = rect.width(),
                    height = rect.height(),
                )
            }
        }

        val parent = parentStack.last() as? Element ?: return
        val parentBoundingBox = parent.boundingBox
        parent.boundingBox = parentBoundingBox?.union(boundingBox) ?: boundingBox
    }

    private fun checkXMLSpaceAttribute(obj: SvgObject) {
        if (obj is ElementBase) {
            obj.spacePreserve?.let { state.spacePreserve = it }
        }
    }

    /**
     * True when the text container carries explicit PER-CHARACTER geometry
     * (multivalued `x`/`y`/`dx`/`dy` lists); bidi-override reordering is
     * skipped for its direct chunks (reordered positions would need
     * spec-ambiguous mapping — documented G12 limitation). Single values
     * only place the line start / shift uniformly, so reordering stays
     * safe with them.
     */
    private fun hasExplicitPositioning(parent: TextContainer): Boolean {
        val positioned = parent as? TextPositionedContainer ?: return false
        return (positioned.x?.size ?: 0) > 1 ||
            (positioned.y?.size ?: 0) > 1 ||
            (positioned.dx?.size ?: 0) > 1 ||
            (positioned.dy?.size ?: 0) > 1
    }

    private fun display(): Boolean = state.style.display ?: true
    private fun visible(): Boolean = state.style.visibility ?: true
}
