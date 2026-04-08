package com.skoki.rendering;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.skoki.model.SkiJump;
import com.skoki.model.SkiJumper;

/**
 * 3D game renderer using LibGDX {@link ModelBatch}.
 *
 * <p>Creates and renders:</p>
 * <ul>
 *   <li>The ski jump hill (inrun ramp, takeoff table, landing slope)</li>
 *   <li>The ski jumper model (simple capsule)</li>
 *   <li>Terrain and background mountains</li>
 *   <li>A perspective camera that follows the jumper</li>
 * </ul>
 */
public class GameRenderer implements Disposable {

    private static final float WORLD_SCALE = 1.0f; // 1 unit = 1 metre

    // LibGDX rendering
    private final ModelBatch modelBatch;
    private final Environment environment;
    private final PerspectiveCamera camera;

    // 3D models
    private final Array<ModelInstance> hillInstances = new Array<>();
    private ModelInstance jumperInstance;

    // Raw model resources (must be disposed)
    private final Array<Model> models = new Array<>();

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public GameRenderer() {
        modelBatch = new ModelBatch();
        environment = buildEnvironment();
        camera = buildCamera();
    }

    // -------------------------------------------------------------------------
    // Hill / scene initialisation
    // -------------------------------------------------------------------------

    /**
     * (Re-)build the 3D hill geometry for the given ski jump.
     * Call once per jump selection.
     *
     * @param hill the selected ski jump hill
     */
    public void loadHill(SkiJump hill) {
        // Dispose existing hill models
        for (ModelInstance mi : hillInstances) {
            // Instances don't own models; models are in the models array
        }
        hillInstances.clear();
        for (Model m : models) m.dispose();
        models.clear();

        ModelBuilder mb = new ModelBuilder();

        // ----- Snow/ground plane -----
        Model groundModel = mb.createBox(500f, 0.5f, 60f,
                new Material(ColorAttribute.createDiffuse(Color.WHITE)),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        models.add(groundModel);
        ModelInstance ground = new ModelInstance(groundModel);
        ground.transform.setToTranslation(0, -0.25f, 0);
        hillInstances.add(ground);

        // ----- Inrun ramp -----
        float inrunLen  = (float) hill.getInrunLength();
        float inrunAngle = (float) hill.getInrunAngle();
        float startY    = (float) hill.getStartY();

        Model inrunModel = mb.createBox(inrunLen, 1.0f, 4.0f,
                new Material(ColorAttribute.createDiffuse(new Color(0.85f, 0.9f, 1.0f, 1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        models.add(inrunModel);
        ModelInstance inrun = new ModelInstance(inrunModel);
        // Position: centre of inrun in X is -inrunLen/2*cos(angle), Y is startY/2
        float cx = -(float)(hill.getInrunLength() * 0.5 * Math.cos(Math.toRadians(inrunAngle)));
        float cy = (float)(startY * 0.5);
        inrun.transform.setToTranslation(cx, cy, 0);
        inrun.transform.rotate(Vector3.Z, inrunAngle);
        hillInstances.add(inrun);

        // ----- Takeoff table (flat short platform) -----
        float tableLen = (float) hill.getTableLength();
        Model tableModel = mb.createBox(tableLen, 0.3f, 4.5f,
                new Material(ColorAttribute.createDiffuse(new Color(0.9f, 0.95f, 1.0f, 1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        models.add(tableModel);
        ModelInstance table = new ModelInstance(tableModel);
        table.transform.setToTranslation(tableLen * 0.5f, 0.15f, 0);
        hillInstances.add(table);

        // ----- Landing slope -----
        float hsLen   = (float) hill.getHillSizeHs();
        float landAngle = (float) hill.getLandingAngle();
        float slopeLen  = (float)(hsLen / Math.cos(Math.toRadians(landAngle)));

        Model slopeModel = mb.createBox(slopeLen * 1.1f, 0.6f, 8f,
                new Material(ColorAttribute.createDiffuse(new Color(0.88f, 0.93f, 1.0f, 1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        models.add(slopeModel);
        ModelInstance slope = new ModelInstance(slopeModel);
        float scx = (float)(hsLen * 0.5);
        float scy = (float)(-hsLen * 0.5 * Math.tan(Math.toRadians(landAngle)));
        slope.transform.setToTranslation(scx, scy, 0);
        slope.transform.rotate(Vector3.Z, -landAngle);
        hillInstances.add(slope);

        // ----- Background mountains -----
        addMountains(mb, (float) hill.getHillSizeHs());

        // ----- Jumper model (capsule approximated as box) -----
        Model jumperModel = mb.createBox(0.5f, 1.8f, 0.4f,
                new Material(ColorAttribute.createDiffuse(new Color(0.2f, 0.2f, 0.8f, 1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        models.add(jumperModel);
        jumperInstance = new ModelInstance(jumperModel);
    }

    private void addMountains(ModelBuilder mb, float hillSize) {
        Color snowColor = new Color(0.75f, 0.8f, 0.85f, 1f);
        float[][] peaks = {
            {-80,  70, -30},
            {-40,  90, -40},
            { 60, 110, -45},
            {120,  80, -35},
            {200,  60, -30}
        };
        for (float[] p : peaks) {
            Model mtn = mb.createBox(60, p[1], 40,
                    new Material(ColorAttribute.createDiffuse(snowColor)),
                    VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
            models.add(mtn);
            ModelInstance mi = new ModelInstance(mtn);
            mi.transform.setToTranslation(p[0], p[1] / 2f + 5, p[2]);
            hillInstances.add(mi);
        }
    }

    // -------------------------------------------------------------------------
    // Render
    // -------------------------------------------------------------------------

    /**
     * Render one frame.
     *
     * @param jumper current jumper state (used for camera and model position)
     */
    public void render(SkiJumper jumper) {
        updateCamera(jumper);

        Gdx.gl.glClearColor(0.4f, 0.6f, 0.9f, 1f); // sky blue
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);

        if (jumperInstance != null) {
            jumperInstance.transform.setToTranslation(
                    (float) jumper.getX(), (float) jumper.getY() + 0.9f, 0);
            // Tilt the jumper model to match flight angle
            float angle = (float) jumper.getFlightAngle();
            jumperInstance.transform.rotate(Vector3.Z, angle);
        }

        modelBatch.begin(camera);
        modelBatch.render(hillInstances, environment);
        if (jumperInstance != null) {
            modelBatch.render(jumperInstance, environment);
        }
        modelBatch.end();
    }

    // -------------------------------------------------------------------------
    // Camera
    // -------------------------------------------------------------------------

    private void updateCamera(SkiJumper jumper) {
        float jx = (float) jumper.getX();
        float jy = (float) jumper.getY();

        // Camera follows the jumper: slightly behind and above
        camera.position.set(jx - 15f, jy + 8f, 25f);
        camera.lookAt(jx + 10f, jy, 0f);
        camera.update();
    }

    private PerspectiveCamera buildCamera() {
        PerspectiveCamera cam = new PerspectiveCamera(67,
                Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        cam.position.set(-20f, 20f, 30f);
        cam.lookAt(0f, 0f, 0f);
        cam.near = 0.5f;
        cam.far  = 800f;
        cam.update();
        return cam;
    }

    // -------------------------------------------------------------------------
    // Environment / lighting
    // -------------------------------------------------------------------------

    private Environment buildEnvironment() {
        Environment env = new Environment();
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.5f, 0.5f, 0.5f, 1f));
        env.add(new DirectionalLight().set(0.9f, 0.9f, 0.9f, -1f, -0.8f, -0.2f));
        return env;
    }

    // -------------------------------------------------------------------------
    // Window resize
    // -------------------------------------------------------------------------

    public void resize(int width, int height) {
        camera.viewportWidth  = width;
        camera.viewportHeight = height;
        camera.update();
    }

    // -------------------------------------------------------------------------
    // Disposable
    // -------------------------------------------------------------------------

    @Override
    public void dispose() {
        modelBatch.dispose();
        for (Model m : models) m.dispose();
        models.clear();
        hillInstances.clear();
    }
}
