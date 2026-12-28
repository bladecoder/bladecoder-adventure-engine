package com.bladecoder.engineeditor.scneditor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Polygon;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ShortArray;
import com.bladecoder.engine.model.AnchorActor;
import com.bladecoder.engine.model.BaseActor;
import com.bladecoder.engine.model.InteractiveActor;
import com.bladecoder.engine.model.ObstacleActor;
import com.bladecoder.engine.model.Scene;
import com.bladecoder.engine.model.SpriteActor;
import com.bladecoder.engine.model.WalkZoneActor;
import com.bladecoder.engine.polygonalpathfinder.NavNodePolygonal;
import com.bladecoder.engineeditor.Ctx;
import com.bladecoder.engineeditor.common.EditorLogger;
import java.util.ArrayList;

public class CanvasDrawer {
  public static final float CORNER_DIST = 20;

  private static final Color MOUSESELECTION_FILL_COLOR = new Color(0.2f, 0.2f, 0.8f, 0.4f);
  private static final Color MOUSESELECTION_STROKE_COLOR = new Color(0.2f, 0.2f, 0.8f, 1f);
  private static final Color WALKZONE_SELECTION_FILL_COLOR = new Color(0f, 1f, 0f, 0.4f);

  private final ShapeRenderer drawer = new ShapeRenderer();
  private final EarClippingTriangulator triangulator = new EarClippingTriangulator();
  private OrthographicCamera camera;

  public CanvasDrawer() {}

  public void setCamera(OrthographicCamera camera) {
    this.camera = camera;
  }

  public void drawBBoxActors(Scene scn, boolean showSpriteBounds) {
    drawer.setProjectionMatrix(camera.combined);
    drawer.setTransformMatrix(new Matrix4());
    drawer.begin(ShapeType.Line);
    Gdx.gl20.glLineWidth(2f);

    for (BaseActor a : scn.getActors().values()) {

      if (!Ctx.project.isEditorVisible(a)) continue;

      Polygon p = a.getBBox();

      if (p == null) {
        EditorLogger.error("ERROR DRAWING BBOX FOR: " + a.getId());
      }

      // Rectangle r = a.getBBox().getBoundingRectangle();

      if (a instanceof ObstacleActor) {
        drawer.setColor(Scene.OBSTACLE_COLOR);
        drawer.polygon(p.getTransformedVertices());
      } else if (a instanceof InteractiveActor) {
        InteractiveActor iActor = (InteractiveActor) a;

        if (a instanceof SpriteActor && !showSpriteBounds) continue;

        if (!scn.getLayer(iActor.getLayer()).isVisible()) continue;

        drawer.setColor(Scene.ACTOR_BBOX_COLOR);
        if (p.getTransformedVertices().length > 2) drawer.polygon(p.getTransformedVertices());
      } else if (a instanceof WalkZoneActor) {
        drawer.setColor(Scene.WALKZONE_COLOR);
        if (p.getTransformedVertices().length > 2) drawer.polygon(p.getTransformedVertices());
      }

      // drawer.rect(r.getX(), r.getY(), r.getWidth(), r.getHeight());
    }

    drawer.end();
    Gdx.gl20.glLineWidth(1f);

    for (BaseActor a : scn.getActors().values()) {
      if (a instanceof AnchorActor && Ctx.project.isEditorVisible(a)) {
        Polygon p = a.getBBox();
        if (p != null) drawCross(p.getX(), p.getY(), Scene.ANCHOR_COLOR);
      }
    }
  }

  public void drawBBoxWalkZone(Scene scn, boolean lineOfSight) {

    if (scn.getPolygonalNavGraph() != null) {
      drawer.setProjectionMatrix(camera.combined);
      drawer.setTransformMatrix(new Matrix4());
      drawer.begin(ShapeType.Line);
      drawer.setColor(Scene.WALKZONE_COLOR);
      Gdx.gl20.glLineWidth(2f);
      drawer.polygon(scn.getPolygonalNavGraph().getWalkZone().getTransformedVertices());
      drawer.end();
      Gdx.gl20.glLineWidth(1f);

      // DRAW LINEs OF SIGHT
      if (lineOfSight) {
        drawer.begin(ShapeType.Line);
        drawer.setColor(Color.WHITE);
        ArrayList<NavNodePolygonal> nodes = scn.getPolygonalNavGraph().getGraphNodes();
        for (NavNodePolygonal n : nodes) {
          for (NavNodePolygonal n2 : n.neighbors) {
            drawer.line(n.x, n.y, n2.x, n2.y);
          }
        }
        drawer.end();
      }
    }
  }

  public void drawSelectedActor(BaseActor selectedActor) {
    // Gdx.gl20.glLineWidth(3);
    Gdx.gl20.glEnable(GL20.GL_BLEND);
    // Gdx.gl20.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

    drawer.setProjectionMatrix(camera.combined);
    // drawer.setTransformMatrix(new Matrix4());

    if (selectedActor instanceof AnchorActor) {
      drawer.begin(ShapeRenderer.ShapeType.Line);
      drawer.setColor(MOUSESELECTION_STROKE_COLOR);
      Gdx.gl20.glLineWidth(2f);
      drawer.rect(
          selectedActor.getX() - Scene.ANCHOR_RADIUS,
          selectedActor.getY() - Scene.ANCHOR_RADIUS,
          Scene.ANCHOR_RADIUS * 2,
          Scene.ANCHOR_RADIUS * 2);
      drawer.end();
      Gdx.gl20.glLineWidth(1f);
    } else {

      Polygon p = selectedActor.getBBox();

      Rectangle rect = p.getBoundingRectangle();
      boolean isWalkZone = selectedActor instanceof WalkZoneActor;
      Color selectionFillColor =
          isWalkZone ? WALKZONE_SELECTION_FILL_COLOR : MOUSESELECTION_FILL_COLOR;
      Color selectionStrokeColor = isWalkZone ? Scene.WALKZONE_COLOR : MOUSESELECTION_STROKE_COLOR;

      float[] verts = null;
      if ((!(selectedActor instanceof SpriteActor)
              || !((SpriteActor) selectedActor).isBboxFromRenderer())
          && !(selectedActor instanceof AnchorActor)) {
        verts = selectedActor.getBBox().getTransformedVertices();
      }

      drawer.begin(ShapeRenderer.ShapeType.Filled);
      drawer.setColor(selectionFillColor);
      if (isWalkZone) {
        Gdx.gl20.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        drawFilledPolygon(verts);
      } else {
        drawer.rect(rect.x, rect.y, rect.width, rect.height);
      }
      drawer.end();

      if (verts != null) {
        drawer.begin(ShapeRenderer.ShapeType.Filled);
        drawer.setColor(selectionStrokeColor);
        drawSelectionHandles(verts);
        drawer.end();
      }

      drawer.begin(ShapeRenderer.ShapeType.Line);
      drawer.setColor(selectionStrokeColor);
      Gdx.gl20.glLineWidth(2f);
      if (isWalkZone) {
        drawer.polygon(verts);
      } else {
        drawer.rect(rect.x, rect.y, rect.width, rect.height);
      }

      if (verts != null) drawSelectionHandles(verts);

      drawer.end();
      Gdx.gl20.glLineWidth(1f);

      // DRAW REFPOINT
      if (selectedActor instanceof InteractiveActor) {
        Vector2 refPoint = ((InteractiveActor) selectedActor).getRefPoint();
        float orgX = selectedActor.getX() + refPoint.x;
        float orgY = selectedActor.getY() + refPoint.y;
        drawCross(orgX, orgY, MOUSESELECTION_STROKE_COLOR);
      }
    }
  }

  private void drawFilledPolygon(float[] verts) {
    if (verts == null || verts.length < 6) return;

    ShortArray triangles = triangulator.computeTriangles(verts);
    for (int i = 0; i < triangles.size; i += 3) {
      int v1 = triangles.get(i) * 2;
      int v2 = triangles.get(i + 1) * 2;
      int v3 = triangles.get(i + 2) * 2;
      drawer.triangle(verts[v1], verts[v1 + 1], verts[v2], verts[v2 + 1], verts[v3], verts[v3 + 1]);
    }
  }

  private void drawSelectionHandles(float[] verts) {
    for (int i = 0; i < verts.length; i += 2)
      drawer.rect(
          verts[i] - CORNER_DIST / 2, verts[i + 1] - CORNER_DIST / 2, CORNER_DIST, CORNER_DIST);
  }

  private void drawCross(float x, float y, Color color) {
    drawer.setProjectionMatrix(camera.combined);
    drawer.setTransformMatrix(new Matrix4());
    drawer.begin(ShapeType.Line);
    drawer.setColor(color);
    Gdx.gl20.glLineWidth(2f);
    drawer.line(x - Scene.ANCHOR_RADIUS, y, x + Scene.ANCHOR_RADIUS, y);
    drawer.line(x, y - Scene.ANCHOR_RADIUS, x, y + Scene.ANCHOR_RADIUS);
    drawer.end();
    Gdx.gl20.glLineWidth(1f);
  }

  public void drawBGBounds() {
    // Gdx.gl20.glEnable(GL20.GL_BLEND);
    // Gdx.gl20.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

    drawer.setProjectionMatrix(camera.combined);
    drawer.setTransformMatrix(new Matrix4());

    drawer.begin(ShapeRenderer.ShapeType.Line);
    drawer.setColor(Color.MAGENTA);
    drawer.rect(0, 0, Ctx.project.getWorld().getWidth(), Ctx.project.getWorld().getHeight());
    drawer.end();
  }

  public void drawPolygonVertices(Polygon p, Color c) {
    float[] verts = p.getTransformedVertices();

    drawer.setProjectionMatrix(camera.combined);
    drawer.setTransformMatrix(new Matrix4());

    drawer.begin(ShapeRenderer.ShapeType.Line);
    drawer.setColor(c);

    for (int i = 0; i < verts.length; i += 2)
      drawer.rect(
          verts[i] - CORNER_DIST / 2, verts[i + 1] - CORNER_DIST / 2, CORNER_DIST, CORNER_DIST);

    drawer.end();
  }
}
