package dev.deftu.bettercloaks.config

import dev.deftu.bettercloaks.BetterCloaks
import dev.deftu.bettercloaks.core.elytra.WingFeel
import dev.deftu.bettercloaks.core.elytra.WingFeelPreset
import dev.deftu.bettercloaks.core.elytra.WingLook
import dev.deftu.bettercloaks.core.elytra.WingStyle
import dev.deftu.bettercloaks.core.physics.CapeLook
import dev.deftu.bettercloaks.core.physics.Detail
import dev.deftu.bettercloaks.core.physics.Feel
import dev.deftu.bettercloaks.core.physics.FeelPreset
import dev.deftu.bettercloaks.core.physics.MotionModel
import dev.deftu.bettercloaks.core.physics.capeStyle
import dev.deftu.bettercloaks.core.source.CapeSources
import dev.deftu.bettercloaks.core.source.LocalSource
import dev.deftu.bettercloaks.editor.EditorScreen
import dev.deftu.bettercloaks.optifine.screen.OptiFineScreen
import dev.deftu.bettercloaks.source.SourcedCapes
import net.fabricmc.loader.api.FabricLoader
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.KtConfig
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import java.net.URI
import kotlin.math.roundToInt
import kotlin.reflect.KProperty

object BetterCloaksConfig : KtConfig("bettercloaks.json", BetterCloaks.NAME, Category.VISUALS, BetterCloaks.ICON) {
    private const val STYLE = "bettercloaks.config.category.style"
    private const val SHAPE = "bettercloaks.config.section.shape"
    private const val PHYSICS = "bettercloaks.config.section.physics"
    private const val MOVEMENT = "bettercloaks.config.section.movement"
    private const val LIMITS = "bettercloaks.config.section.limits"
    private const val WAVE = "bettercloaks.config.section.wave"
    private const val ELYTRA = "bettercloaks.config.category.elytra"
    private const val WORLD = "bettercloaks.config.category.world"
    private const val WIND = "bettercloaks.config.section.wind"
    private const val PERFORMANCE = "bettercloaks.config.section.performance"
    private const val MAX_SWING = 120f
    private const val ELYTRA_MOD = "better-elytra-render"
    private const val PERCENT = 100f
    private const val SOURCES = "bettercloaks.config.category.sources"
    private const val EFFECTS = "bettercloaks.config.section.effects"
    private const val SUPPORT = "bettercloaks.config.category.support"

    var enabled by masterToggle()

    var look by dropdown(
        name = "bettercloaks.config.look",
        defaultOption = CapeLook.SMOOTH,
        options = CapeLook.entries.toTypedArray(),
        description = "bettercloaks.config.look.description",
        category = STYLE,
        subcategory = STYLE,
        stringTransformer = ::lookLabel,
    )
    var feel by dropdown(
        name = "bettercloaks.config.feel",
        defaultOption = FeelOption.VANILLA_PLUS,
        options = FeelOption.entries.toTypedArray(),
        description = "bettercloaks.config.feel.description",
        category = STYLE,
        subcategory = STYLE,
        stringTransformer = FeelOption::label,
    )
    var motion by dropdown(
        name = "bettercloaks.config.motion",
        defaultOption = Motion.AUTO,
        options = Motion.entries.toTypedArray(),
        description = "bettercloaks.config.motion.description",
        category = STYLE,
        subcategory = SHAPE,
        stringTransformer = Motion::label,
    )
    var detail by dropdown(
        name = "bettercloaks.config.detail",
        defaultOption = Detail.MEDIUM,
        options = Detail.entries.toTypedArray(),
        description = "bettercloaks.config.detail.description",
        category = STYLE,
        subcategory = SHAPE,
        stringTransformer = ::detailLabel,
    )
    var snapStep by slider(name = "bettercloaks.config.snapStep", def = 0.25f, min = 0f, max = 1f, step = 0.125f, unit = "bettercloaks.config.unit.px", description = "bettercloaks.config.snapStep.description", category = STYLE, subcategory = SHAPE)
    var thickness by slider(name = "bettercloaks.config.thickness", def = 1f, min = 0.25f, max = 2f, step = 0.25f, unit = "bettercloaks.config.unit.px", category = STYLE, subcategory = SHAPE)
    var gap by slider(name = "bettercloaks.config.gap", def = 0f, min = 0f, max = 3f, step = 0.25f, unit = "bettercloaks.config.unit.px", description = "bettercloaks.config.gap.description", category = STYLE, subcategory = SHAPE)
    var restTilt by slider(name = "bettercloaks.config.restTilt", def = 6f, min = 0f, max = 30f, step = 1f, unit = "bettercloaks.config.unit.degrees", description = "bettercloaks.config.restTilt.description", category = STYLE, subcategory = SHAPE)

    var gravity by slider(name = "bettercloaks.config.gravity", def = 320f, min = 50f, max = 800f, step = 10f, category = STYLE, subcategory = PHYSICS)
    var damping by slider(name = "bettercloaks.config.damping", def = 0.08f, min = 0.01f, max = 0.3f, step = 0.01f, description = "bettercloaks.config.damping.description", category = STYLE, subcategory = PHYSICS)
    var stiffness by slider(name = "bettercloaks.config.stiffness", def = 0.5f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.stiffness.description", category = STYLE, subcategory = PHYSICS)
    var shear by slider(name = "bettercloaks.config.shear", def = 0.8f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.shear.description", category = STYLE, subcategory = PHYSICS)
    var iterations by slider(name = "bettercloaks.config.iterations", def = 4f, min = 1f, max = 10f, step = 1f, description = "bettercloaks.config.iterations.description", category = STYLE, subcategory = PHYSICS)

    var follow by slider(name = "bettercloaks.config.follow", def = 0.2f, min = 0f, max = 0.95f, step = 0.05f, description = "bettercloaks.config.follow.description", category = STYLE, subcategory = MOVEMENT)
    var edgeDrag by slider(name = "bettercloaks.config.edgeDrag", def = 0.2f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.edgeDrag.description", category = STYLE, subcategory = MOVEMENT)
    var billow by slider(name = "bettercloaks.config.billow", def = 0f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.billow.description", category = STYLE, subcategory = MOVEMENT)
    var forwardResponse by slider(name = "bettercloaks.config.forwardResponse", def = 1f, min = 0f, max = 3f, step = 0.1f, category = STYLE, subcategory = MOVEMENT)
    var sideResponse by slider(name = "bettercloaks.config.sideResponse", def = 1f, min = 0f, max = 3f, step = 0.1f, category = STYLE, subcategory = MOVEMENT)
    var verticalResponse by slider(name = "bettercloaks.config.verticalResponse", def = 1f, min = 0f, max = 3f, step = 0.1f, category = STYLE, subcategory = MOVEMENT)
    var turnResponse by slider(name = "bettercloaks.config.turnResponse", def = 1f, min = 0f, max = 3f, step = 0.1f, category = STYLE, subcategory = MOVEMENT)
    var turnLag by slider(name = "bettercloaks.config.turnLag", def = 0f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.turnLag.description", category = STYLE, subcategory = MOVEMENT)

    var maxSwing by slider(name = "bettercloaks.config.maxSwing", def = MAX_SWING, min = 10f, max = MAX_SWING, step = 5f, unit = "bettercloaks.config.unit.degrees", category = STYLE, subcategory = LIMITS)
    var maxSideSwing by slider(name = "bettercloaks.config.maxSideSwing", def = 40f, min = 0f, max = 90f, step = 5f, unit = "bettercloaks.config.unit.degrees", category = STYLE, subcategory = LIMITS)
    var maxTwist by slider(name = "bettercloaks.config.maxTwist", def = 35f, min = 0f, max = 90f, step = 5f, unit = "bettercloaks.config.unit.degrees", description = "bettercloaks.config.maxTwist.description", category = STYLE, subcategory = LIMITS)

    var waveAmplitude by slider(name = "bettercloaks.config.waveAmplitude", def = 0f, min = 0f, max = 200f, step = 5f, description = "bettercloaks.config.waveAmplitude.description", category = STYLE, subcategory = WAVE)
    var waveSpeed by slider(name = "bettercloaks.config.waveSpeed", def = 0.8f, min = 0.1f, max = 3f, step = 0.1f, unit = "bettercloaks.config.unit.per_second", category = STYLE, subcategory = WAVE)
    var waveLength by slider(name = "bettercloaks.config.waveLength", def = 20f, min = 4f, max = 64f, step = 1f, unit = "bettercloaks.config.unit.px", category = STYLE, subcategory = WAVE)
    var sideWave by slider(name = "bettercloaks.config.sideWave", def = 0f, min = 0f, max = 1f, step = 0.05f, category = STYLE, subcategory = WAVE)
    var windResponse by slider(name = "bettercloaks.config.windResponse", def = 0.5f, min = 0f, max = 3f, step = 0.1f, description = "bettercloaks.config.windResponse.description", category = STYLE, subcategory = WAVE)

    var elytraLook by dropdown(
        name = "bettercloaks.config.look",
        defaultOption = WingLook.VANILLA,
        options = WingLook.entries.toTypedArray(),
        description = "bettercloaks.config.elytraLook.description",
        category = ELYTRA,
        subcategory = STYLE,
        stringTransformer = ::wingLookLabel,
    )
    var elytraFeel by dropdown(
        name = "bettercloaks.config.feel",
        defaultOption = ElytraFeel.VANILLA_PLUS,
        options = ElytraFeel.entries.toTypedArray(),
        description = "bettercloaks.config.elytraFeel.description",
        category = ELYTRA,
        subcategory = STYLE,
        stringTransformer = ElytraFeel::label,
    )
    var elytraAmount by slider(name = "bettercloaks.config.elytraAmount", def = 100f, min = 10f, max = 200f, step = 5f, unit = "bettercloaks.config.unit.percent", description = "bettercloaks.config.elytraAmount.description", category = ELYTRA, subcategory = STYLE)
    var fitElytra by switch(name = "bettercloaks.config.fitElytra", def = true, description = "bettercloaks.config.fitElytra.description", category = ELYTRA, subcategory = SHAPE)
    var elytraThickness by slider(name = "bettercloaks.config.thickness", def = 1f, min = 0.25f, max = 4f, step = 0.25f, unit = "bettercloaks.config.unit.px", category = ELYTRA, subcategory = SHAPE)

    var elytraLift by slider(name = "bettercloaks.config.elytraLift", def = 1f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraLift.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraIdle by slider(name = "bettercloaks.config.elytraIdle", def = 0.05f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraIdle.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraIdleSpeed by slider(name = "bettercloaks.config.elytraIdleSpeed", def = 0.25f, min = 0.05f, max = 1f, step = 0.05f, unit = "bettercloaks.config.unit.per_second", category = ELYTRA, subcategory = MOVEMENT)
    var elytraRestOpen by slider(name = "bettercloaks.config.elytraRestOpen", def = 0f, min = 0f, max = 1f, step = 0.05f, category = ELYTRA, subcategory = MOVEMENT)
    var elytraFallOpen by slider(name = "bettercloaks.config.elytraFallOpen", def = 0.15f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraFallOpen.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraFlap by slider(name = "bettercloaks.config.elytraFlap", def = 0f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraFlap.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraFlapSpeed by slider(name = "bettercloaks.config.elytraFlapSpeed", def = 2f, min = 0.5f, max = 8f, step = 0.1f, unit = "bettercloaks.config.unit.per_second", category = ELYTRA, subcategory = MOVEMENT)
    var elytraEffort by slider(name = "bettercloaks.config.elytraEffort", def = 0f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraEffort.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraTuck by slider(name = "bettercloaks.config.elytraTuck", def = 0.5f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraTuck.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraBank by slider(name = "bettercloaks.config.elytraBank", def = 0.35f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraBank.description", category = ELYTRA, subcategory = MOVEMENT)
    var elytraFlex by slider(name = "bettercloaks.config.elytraFlex", def = 0.35f, min = 0f, max = 1f, step = 0.05f, description = "bettercloaks.config.elytraFlex.description", category = ELYTRA, subcategory = MOVEMENT)

    var wind by switch(name = "bettercloaks.config.wind", def = false, description = "bettercloaks.config.wind.description", category = WORLD, subcategory = WIND)
    var windStrength by slider(name = "bettercloaks.config.windStrength", def = 1f, min = 0.1f, max = 3f, step = 0.1f, category = WORLD, subcategory = WIND)

    var fullDetailDistance by slider(name = "bettercloaks.config.fullDetailDistance", def = 16f, min = 4f, max = 64f, step = 1f, unit = "bettercloaks.config.unit.blocks", description = "bettercloaks.config.fullDetailDistance.description", category = WORLD, subcategory = PERFORMANCE)
    var motionDistance by slider(name = "bettercloaks.config.motionDistance", def = 48f, min = 8f, max = 128f, step = 1f, unit = "bettercloaks.config.unit.blocks", description = "bettercloaks.config.motionDistance.description", category = WORLD, subcategory = PERFORMANCE)

    var sources by Provider(
        def = arrayOf(LocalSource.label, CapeSources.MOJANG_LABEL),
        name = "bettercloaks.config.sources",
        description = "bettercloaks.config.sources.description",
        category = SOURCES,
        subcategory = SOURCES,
        type = Array<String>::class.java,
        visualizer = Visualizer { CapeSourcesOption(it) },
    ).fullWidth()

    val editCape by button(
        name = "bettercloaks.config.editCape",
        text = "bettercloaks.config.editCape.button",
        description = "bettercloaks.config.editCape.description",
        category = SOURCES,
        subcategory = SOURCES,
    ) {
        EditorScreen.open()
    }

    val optifineCape by button(
        name = "bettercloaks.config.optifineCape",
        text = "bettercloaks.config.optifineCape.button",
        description = "bettercloaks.config.optifineCape.description",
        category = SOURCES,
        subcategory = SOURCES,
    ) {
        OptiFineScreen.open()
    }

    val clearCache by button(
        name = "bettercloaks.config.clearCache",
        text = "bettercloaks.config.clearCache.button",
        description = "bettercloaks.config.clearCache.description",
        category = SOURCES,
        subcategory = SOURCES,
    ) {
        SourcedCapes.clear()
    }

    var glintYou by effect("glintYou")
    var glintOthers by effect("glintOthers")
    var upsideDownYou by effect("upsideDownYou")
    var upsideDownOthers by effect("upsideDownOthers")

    val openDiscord by button(
        name = "bettercloaks.config.discord.title",
        text = "bettercloaks.config.discord.button",
        description = "bettercloaks.config.discord.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/discord")) }

    val reportBug by button(
        name = "bettercloaks.config.issues.title",
        text = "bettercloaks.config.issues.button",
        description = "bettercloaks.config.issues.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://github.com/Deftu/BetterCloaks/issues")) }

    val copyDebugInfo by button(
        name = "bettercloaks.config.debug_info.title",
        text = "bettercloaks.config.debug_info.button",
        description = "bettercloaks.config.debug_info.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DebugInfo.copy() }

    val openKofi by button(
        name = "bettercloaks.config.kofi.title",
        text = "bettercloaks.config.kofi.button",
        description = "bettercloaks.config.kofi.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/kofi")) }

    val moreMods by button(
        name = "bettercloaks.config.more_mods.title",
        text = "bettercloaks.config.more_mods.button",
        description = "bettercloaks.config.more_mods.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/modrinth")) }

    private val feelOptions: List<KProperty<*>> = listOf(
        ::gravity, ::damping, ::stiffness, ::shear, ::iterations,
        ::follow, ::edgeDrag, ::billow, ::forwardResponse, ::sideResponse, ::verticalResponse, ::turnResponse, ::turnLag,
        ::maxSwing, ::maxSideSwing, ::maxTwist,
        ::waveAmplitude, ::waveSpeed, ::waveLength, ::sideWave, ::windResponse,
    )

    private val elytraFeelOptions: List<KProperty<*>> = listOf(
        ::elytraLift, ::elytraIdle, ::elytraIdleSpeed, ::elytraRestOpen, ::elytraFallOpen, ::elytraFlap, ::elytraFlapSpeed,
        ::elytraEffort, ::elytraTuck, ::elytraBank, ::elytraFlex,
    )

    private val elytraOptions = elytraFeelOptions + listOf(::elytraLook, ::elytraFeel, ::elytraAmount, ::fitElytra, ::elytraThickness)

    private val shapeOptions: List<KProperty<*>> = listOf(
        ::enabled, ::look, ::motion, ::detail, ::snapStep, ::thickness, ::gap, ::restTilt,
        ::wind, ::windStrength, ::fullDetailDistance, ::motionDistance, ::sources,
        ::glintYou, ::glintOthers, ::upsideDownYou, ::upsideDownOthers,
    )

    // 1.8.9 has no elytra. The other mod poses the wings itself, and both at once would add up.
    private val noElytra: Boolean
        get() =
            //? if >=1.21 {
            FabricLoader.getInstance().isModLoaded(ELYTRA_MOD)
            //?} else {
            /*true
            *///?}

    // A profile brings its own Custom values.
    private var switchingProfile = false
    private val customStart = CustomStart(FeelPreset.VANILLA_PLUS.feel) { if (!switchingProfile) loadCustom(it) }
    private val elytraCustomStart = CustomStart(WingFeelPreset.VANILLA_PLUS.feel) { if (!switchingProfile) loadCustom(it) }

    @Volatile
    var settings: CapeSettings = build()
        private set

    init {
        for (option in feelOptions) hideIf(option) { feel != FeelOption.CUSTOM }
        hideIf(::snapStep) { look != CapeLook.PIXEL && look != CapeLook.VOXEL }
        hideIf(::detail) { settings.style.model == MotionModel.CHAIN }
        hideIf(::windStrength) { !wind }
        hideIf(::editCape) { !LocalSource.enabled }
        for (option in elytraOptions) hideIf(option) { noElytra }
        for (option in elytraFeelOptions) hideIf(option) { elytraFeel != ElytraFeel.CUSTOM }
        hideIf(::elytraAmount) { elytraFeel == ElytraFeel.VANILLA }
        for (option in listOf(::elytraThickness, ::elytraFlex)) hideIf(option) { elytraLook == WingLook.VANILLA }

        onChange(::feel) { customStart.pick(feel.preset?.feel) }
        onChange(::elytraFeel) { elytraCustomStart.pick(elytraFeel.preset?.feel) }
        for (option in feelOptions + shapeOptions + elytraOptions + ::feel) onChange(option) { rebuild() }

        ConfigManager.addProfileChangeListener(object : ConfigManager.ProfileChangeListener {
            override fun onProfileUnloading(profile: String) {
                switchingProfile = true
            }

            override fun onProfileChanged(newProfile: String) = Unit

            override fun onProfileOperationFinished() {
                switchingProfile = false
            }
        })
        feel.preset?.let { customStart.pick(it.feel) }
        elytraFeel.preset?.let { elytraCustomStart.pick(it.feel) }
        rebuild()
    }

    private fun <T> onChange(option: KProperty<T>, action: () -> Unit) {
        addCallback(option) {
            action()
            false
        }
    }

    private fun rebuild() {
        settings = build()
        tree?.map?.values?.forEach { (it as? Property<*>)?.revaluateDisplay() }
    }

    private fun loadCustom(from: Feel) {
        gravity = from.gravity
        damping = from.damping
        stiffness = from.stiffness
        shear = from.shear
        iterations = from.iterations.toFloat()
        follow = from.follow
        edgeDrag = from.edgeDrag
        billow = from.billow
        forwardResponse = from.forwardResponse
        sideResponse = from.sideResponse
        verticalResponse = from.verticalResponse
        turnResponse = from.turnResponse
        turnLag = from.turnLag
        maxSwing = from.maxSwing
        maxSideSwing = from.maxSideSwing
        maxTwist = from.maxTwist
        waveAmplitude = from.waveAmplitude
        waveSpeed = from.waveSpeed
        waveLength = from.waveLength
        sideWave = from.sideWave
        windResponse = from.windResponse
    }

    private fun loadCustom(from: WingFeel) {
        elytraLift = from.lift
        elytraIdle = from.idle
        elytraIdleSpeed = from.idleSpeed
        elytraRestOpen = from.restOpen
        elytraFallOpen = from.fallOpen
        elytraFlap = from.flap
        elytraFlapSpeed = from.flapSpeed
        elytraEffort = from.effort
        elytraTuck = from.tuck
        elytraBank = from.bank
        elytraFlex = from.flex
    }

    private fun build(): CapeSettings = CapeSettings(
        enabled = enabled,
        style = capeStyle(
            look = look,
            model = motion.model,
            detail = detail,
            thickness = thickness,
            gap = gap,
            restTilt = restTilt,
            snapStep = snapStep,
            feel = feel.preset?.feel ?: customFeel(),
        ),
        wings = if (enabled && !noElytra) wingStyle() else WingStyle.VANILLA,
        windStrength = if (wind) windStrength else 0f,
        fullDetailDistance = fullDetailDistance,
        motionDistance = maxOf(motionDistance, fullDetailDistance),
        sources = CapeSources.order(sources),
        glintYou = glintYou,
        glintOthers = glintOthers,
        upsideDownYou = upsideDownYou,
        upsideDownOthers = upsideDownOthers,
    )

    private fun wingStyle() = WingStyle(
        look = elytraLook,
        feel = (elytraFeel.preset?.feel ?: customWingFeel()).scaled(elytraAmount / PERCENT),
        fitted = fitElytra,
        thickness = elytraThickness,
    )

    private fun effect(id: String) = dropdown(
        name = "bettercloaks.config.$id",
        defaultOption = EffectMode.SOURCE,
        options = EffectMode.entries.toTypedArray(),
        description = "bettercloaks.config.$id.description",
        category = SOURCES,
        subcategory = EFFECTS,
        stringTransformer = EffectMode::label,
    )

    private fun customFeel() = Feel(
        gravity = gravity,
        damping = damping,
        stiffness = stiffness,
        shear = shear,
        iterations = iterations.roundToInt(),
        follow = follow,
        edgeDrag = edgeDrag,
        forwardResponse = forwardResponse,
        sideResponse = sideResponse,
        verticalResponse = verticalResponse,
        turnResponse = turnResponse,
        maxSwing = maxSwing.coerceAtMost(MAX_SWING),
        maxSideSwing = maxSideSwing,
        maxTwist = maxTwist,
        windResponse = windResponse,
        waveAmplitude = waveAmplitude,
        waveSpeed = waveSpeed,
        waveLength = waveLength,
        sideWave = sideWave,
        billow = billow,
        turnLag = turnLag,
    )

    private fun customWingFeel() = WingFeel(
        lift = elytraLift,
        idle = elytraIdle,
        idleSpeed = elytraIdleSpeed,
        restOpen = elytraRestOpen,
        fallOpen = elytraFallOpen,
        flap = elytraFlap,
        flapSpeed = elytraFlapSpeed,
        effort = elytraEffort,
        tuck = elytraTuck,
        bank = elytraBank,
        flex = elytraFlex,
    )

    private fun wingLookLabel(look: WingLook) = "bettercloaks.config.elytraLook.${look.name.lowercase()}"

    private fun lookLabel(look: CapeLook) = "bettercloaks.config.look.${look.name.lowercase()}"

    private fun detailLabel(detail: Detail) = "bettercloaks.config.detail.${detail.name.lowercase()}"

    enum class Motion(val model: MotionModel?) {
        AUTO(null),
        CLOTH(MotionModel.CLOTH),
        CHAIN(MotionModel.CHAIN);

        val label get() = "bettercloaks.config.motion.${name.lowercase()}"
    }

    enum class FeelOption(val preset: FeelPreset?) {
        VANILLA_PLUS(FeelPreset.VANILLA_PLUS),
        SILK(FeelPreset.SILK),
        HEAVY(FeelPreset.HEAVY),
        STIFF(FeelPreset.STIFF),
        FLOWING(FeelPreset.FLOWING),
        CLOTH(FeelPreset.CLOTH),
        FLAG(FeelPreset.FLAG),
        WAVEY(FeelPreset.WAVEY),
        BILLOW(FeelPreset.BILLOW),
        CUSTOM(null);

        val label get() = "bettercloaks.config.feel.${name.lowercase()}"
    }

    enum class ElytraFeel(val preset: WingFeelPreset?) {
        VANILLA(WingFeelPreset.VANILLA),
        VANILLA_PLUS(WingFeelPreset.VANILLA_PLUS),
        BIRD(WingFeelPreset.BIRD),
        DRAGON(WingFeelPreset.DRAGON),
        BUTTERFLY(WingFeelPreset.BUTTERFLY),
        ANGEL(WingFeelPreset.ANGEL),
        CUSTOM(null);

        val label get() = "bettercloaks.config.elytraFeel.${name.lowercase()}"
    }
}
