package com.promptplay.app.runtime.three

import android.content.Context
import android.graphics.PixelFormat
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import java.io.File
import java.nio.ByteBuffer

class Game3DRenderer(
    private val context: Context,
    private val surfaceView: SurfaceView,
    private val glbFile: File? = null
) : DefaultLifecycleObserver {

    companion object {
        init {
            Utils.init()
        }
    }

    private lateinit var engine: Engine
    private lateinit var renderer: Renderer
    private lateinit var scene: Scene
    private lateinit var view: View
    private lateinit var camera: Camera
    
    private lateinit var displayHelper: DisplayHelper
    private lateinit var uiHelper: UiHelper
    
    private lateinit var assetLoader: AssetLoader
    private lateinit var resourceLoader: ResourceLoader
    
    private var filamentAsset: FilamentAsset? = null
    
    private val choreographer = Choreographer.getInstance()
    
    private var swapChain: com.google.android.filament.SwapChain? = null
    
    @Volatile
    private var isRendering = false
    
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRendering) return
            choreographer.postFrameCallback(this)
            if (uiHelper.isReadyToRender) {
                swapChain?.let { chain ->
                    if (renderer.beginFrame(chain, frameTimeNanos)) {
                        renderer.render(view)
                        renderer.endFrame()
                    }
                }
            }
        }
    }

    init {
        setupFilament()
        loadGlbModel()
    }

    private fun setupFilament() {
        engine = Engine.create()
        renderer = engine.createRenderer()
        scene = engine.createScene()
        view = engine.createView()
        camera = engine.createCamera(engine.entityManager.create())

        view.camera = camera
        view.scene = scene

        // Transparent background
        scene.skybox = Skybox.Builder().color(0f, 0f, 0f, 0f).build(engine)
        view.blendMode = View.BlendMode.TRANSLUCENT

        displayHelper = DisplayHelper(context)
        
        uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface)
            }
            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let { 
                    engine.destroySwapChain(it)
                    swapChain = null
                }
            }
            override fun onResized(width: Int, height: Int) {
                view.viewport = Viewport(0, 0, width, height)
                val aspect = width.toDouble() / height.toDouble()
                camera.setProjection(45.0, aspect, 0.1, 100.0, Camera.Fov.VERTICAL)
            }
        }
        
        surfaceView.setZOrderOnTop(true)
        surfaceView.holder.setFormat(PixelFormat.TRANSLUCENT)
        uiHelper.attachTo(surfaceView)
    }

    private fun loadGlbModel() {
        assetLoader = AssetLoader(engine, UbershaderProvider(engine), EntityManager.get())
        if (glbFile == null || !glbFile.exists() || glbFile.length() == 0L) return
        
        try {
            val buffer = ByteBuffer.wrap(glbFile.readBytes())
            filamentAsset = assetLoader.createAsset(buffer)
            
            filamentAsset?.let { asset ->
                resourceLoader = ResourceLoader(engine, true)
                resourceLoader.asyncBeginLoad(asset)
                resourceLoader.asyncUpdateLoad()
                
                scene.addEntities(asset.entities)
                
                // Adjust camera to look at the asset
                val boundingBox = asset.boundingBox
                val center = boundingBox.center
                val halfExtent = boundingBox.halfExtent
                val maxExtent = maxOf(halfExtent[0], halfExtent[1], halfExtent[2])
                
                camera.lookAt(
                    center[0].toDouble(), center[1].toDouble(), (center[2] + maxExtent * 3).toDouble(),
                    center[0].toDouble(), center[1].toDouble(), center[2].toDouble(),
                    0.0, 1.0, 0.0
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        super.onResume(owner)
        isRendering = true
        choreographer.postFrameCallback(frameCallback)
    }

    override fun onPause(owner: LifecycleOwner) {
        super.onPause(owner)
        isRendering = false
        choreographer.removeFrameCallback(frameCallback)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        super.onDestroy(owner)
        isRendering = false
        choreographer.removeFrameCallback(frameCallback)
        
        uiHelper.detach()
        
        filamentAsset?.let {
            scene.removeEntities(it.entities)
            assetLoader.destroyAsset(it)
        }
        
        if (::resourceLoader.isInitialized) {
            resourceLoader.destroy()
        }
        assetLoader.destroy()
        
        engine.destroyEntity(camera.entity)
        engine.destroyCameraComponent(camera.entity)
        EntityManager.get().destroy(camera.entity)
        
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyRenderer(renderer)
        engine.destroy()
    }
}
