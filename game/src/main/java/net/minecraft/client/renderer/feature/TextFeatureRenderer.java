package net.minecraft.client.renderer.feature;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public class TextFeatureRenderer extends RenderTypeFeatureRenderer<TextFeatureRenderer.Submit> {
   public static final FeatureRendererType<TextFeatureRenderer.Submit> TYPE = FeatureRendererType.create("Text");

   @Override
   protected void buildGroup(final FeatureFrameContext context, final List<TextFeatureRenderer.Submit> submits) {
      Font font = context.font();
      TextFeatureRenderer.GlyphRenderer glyphRenderer = new TextFeatureRenderer.GlyphRenderer();
      chromium.render.WorldTextCache.beginGroup(); // Chromium: reuse laid-out hologram/sign text

      for (TextFeatureRenderer.Submit submit : submits) {
         glyphRenderer.pose.set(submit.pose());
         glyphRenderer.lightCoords = submit.lightCoords();
         glyphRenderer.displayMode = submit.displayMode();
         if (submit.outlineColor() == 0) {
            Font.PreparedText text = chromium.render.WorldTextCache.prepareText(
               font, submit.string(), submit.x(), submit.y(), submit.color(), submit.dropShadow(), submit.backgroundColor()
            );
            text.visit(glyphRenderer);
         } else {
            Font.PreparedText[] outlined = chromium.render.WorldTextCache.prepareOutlined(
               font, submit.string(), submit.x(), submit.y(), submit.color(), submit.outlineColor()
            );
            Font.PreparedText outline = outlined[0];
            Font.PreparedText text = outlined[1];
            glyphRenderer.displayMode = Font.DisplayMode.NORMAL;
            outline.visit(glyphRenderer);
            glyphRenderer.displayMode = Font.DisplayMode.POLYGON_OFFSET;
            text.visit(glyphRenderer);
         }
      }
   }

   private class GlyphRenderer implements Font.GlyphVisitor {
      private final Matrix4f pose = new Matrix4f();
      private int lightCoords = 15728880;
      private Font.DisplayMode displayMode = Font.DisplayMode.NORMAL;

      @Override
      public void acceptRenderable(final TextRenderable renderable) {
         VertexConsumer builder = TextFeatureRenderer.this.getVertexBuilder(renderable.renderType(this.displayMode));
         renderable.render(this.pose, builder, this.lightCoords, false);
      }
   }

   public record Submit(
      Matrix4fc pose,
      float x,
      float y,
      FormattedCharSequence string,
      boolean dropShadow,
      Font.DisplayMode displayMode,
      int lightCoords,
      int color,
      int backgroundColor,
      int outlineColor
   ) implements SubmitNode {
      @Override
      public FeatureRendererType<TextFeatureRenderer.Submit> featureType() {
         return TextFeatureRenderer.TYPE;
      }
   }
}
