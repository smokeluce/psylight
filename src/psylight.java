import java.applet.Applet;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.image.ColorModel;
import java.awt.image.DirectColorModel;
import java.awt.image.MemoryImageSource;
import java.awt.image.PixelGrabber;
import java.awt.Toolkit;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseEvent;
import java.net.MalformedURLException;
import java.net.URL;

public class psylight extends Applet implements Runnable {

   private String m_bmColor = "assets/psylightcolor.gif";
   private String m_bmBump = "assets/psylightbump.gif";
   private String m_link;
   private String m_descr;
   private int m_garbage = 16;
   private int m_sleep = 20;
   private int m_hred = 32;
   private int m_hgreen = 192;
   private int m_hblue = 192;
   private int m_hexp = 8;

   Dimension m_dimWindow;
   boolean m_bImgLoaded;
   Image m_imgColor;
   Image m_imgBump;
   Thread m_animator;
   ColorModel m_colormodel;
   Dimension m_dimBitmap;
   int[] m_rawColor;
   int[] m_rawBump;
   int[] m_rawPhong;
   int[] m_offsetBump;
   int[] m_bitmap;
   boolean m_bMouseMove;
   int m_iCenterX;
   int m_iCenterY;

   public void stop() {
      if (this.m_animator != null) {
         this.m_animator.stop();
         this.m_animator = null;
      }
   }

   public void paint(Graphics g) {
      if (this.m_animator != null) {
         if (!this.m_bImgLoaded) {
            g.drawString("psylight 2.9 - Loading images...", 10, 20);
            g.drawString("E-Mail: covidinsane@gmail.com", 10, 45);
            g.drawString("For more: github.com/covidinsane/psylight", 10, 62);
            return;
         }

         MemoryImageSource src = new MemoryImageSource(
            this.m_dimBitmap.width,
            this.m_dimBitmap.height,
            this.m_colormodel,
            this.m_bitmap,
            0,
            this.m_dimBitmap.width
         );

         Image img = this.createImage(src);
         g.drawImage(img, 0, 0, this.m_dimWindow.width, this.m_dimWindow.height, this);
      }
   }

   public void start() {
      if (this.m_animator == null) {
         this.m_animator = new Thread(this);
         this.m_animator.setPriority(10);
         this.m_animator.start();
      }
   }

   public void run() {
      float a = 0.0F;
      float b = 0.0F;

      if (!this.m_bImgLoaded) {
         this.repaint();
         MediaTracker tracker = new MediaTracker(this);

         this.m_imgColor = Toolkit.getDefaultToolkit().getImage(m_bmColor);
         this.m_imgBump  = Toolkit.getDefaultToolkit().getImage(m_bmBump);

         tracker.addImage(this.m_imgColor, 0);
         tracker.addImage(this.m_imgBump, 0);

         try {
            tracker.waitForAll();
            this.m_bImgLoaded = !tracker.isErrorAny();
         } catch (InterruptedException e) {}

         if (!this.m_bImgLoaded) {
            this.stop();
            this.getGraphics().drawString("Error loading images!", 10, 40);
            return;
         }

         if (this.m_imgColor.getWidth(this) != this.m_imgBump.getWidth(this) ||
             this.m_imgColor.getHeight(this) != this.m_imgBump.getHeight(this)) {
            this.stop();
            this.getGraphics().drawString("Images must have same extends!", 10, 40);
            return;
         }

         this.m_dimBitmap = new Dimension(
            this.m_imgColor.getWidth(this),
            this.m_imgColor.getHeight(this)
         );

         this.m_bitmap = new int[this.m_dimBitmap.width * this.m_dimBitmap.height];
         this.m_rawColor = new int[this.m_dimBitmap.width * this.m_dimBitmap.height];

         PixelGrabber grabColor = new PixelGrabber(
            this.m_imgColor, 0, 0,
            this.m_dimBitmap.width,
            this.m_dimBitmap.height,
            this.m_rawColor, 0,
            this.m_dimBitmap.width
         );

         try {
            grabColor.grabPixels();
         } catch (InterruptedException e) {
            this.stop();
            this.getGraphics().drawString("Error retrieving image data!", 10, 40);
            return;
         }

         this.m_rawBump = new int[this.m_dimBitmap.width * this.m_dimBitmap.height];

         PixelGrabber grabBump = new PixelGrabber(
            this.m_imgBump, 0, 0,
            this.m_dimBitmap.width,
            this.m_dimBitmap.height,
            this.m_rawBump, 0,
            this.m_dimBitmap.width
         );

         try {
            grabBump.grabPixels();
         } catch (InterruptedException e) {
            this.stop();
            this.getGraphics().drawString("Error retrieving bump data!", 10, 40);
            return;
         }

         this.m_offsetBump = new int[this.m_dimBitmap.width * this.m_dimBitmap.height];

         for (int y = 1; y < this.m_dimBitmap.height - 1; ++y) {
            int idx = y * this.m_dimBitmap.width + 1;

            for (int x = 1; x < this.m_dimBitmap.width - 1; ++x) {
               int dx = ((this.m_rawBump[idx - 1] & 255) >> 1) -
                        ((this.m_rawBump[idx + 1] & 255) >> 1);

               int dy = ((this.m_rawBump[idx - this.m_dimBitmap.width] & 255) >> 1) -
                        ((this.m_rawBump[idx + this.m_dimBitmap.width] & 255) >> 1);

               this.m_offsetBump[idx] = (dx & 255) + ((dy & 255) << 8);
               ++idx;
            }
         }

         this.m_rawPhong = new int[65536];

         for (int py = 0; py < 256; py++) {
            for (int px = 0; px < 256; px++) {
               float fx = ((float)px - 128.0F) / 128.0F;
               float fy = ((float)py - 128.0F) / 128.0F;

               float d = fx*fx + fy*fy;
               float v = (d > 1.0F)
                  ? 0.0F
                  : (float)Math.pow(Math.cos(Math.sqrt(d) * Math.PI / 2.0), this.m_hexp);

               int r = (int)(v * this.m_hred);
               int g = (int)(v * this.m_hgreen);
               int b2 = (int)(v * this.m_hblue);

               if (r < 8 && g < 8 && b2 < 8) r = g = b2 = 0;

               this.m_rawPhong[py * 256 + px] =
                  b2 + (g << 8) + (r << 16);
            }
         }
      }

      this.repaint();
      int garbageCounter = this.m_garbage;

      while (true) {

         if (!this.m_bMouseMove) {
            this.m_iCenterX = (int)(128.0 - ((this.m_dimBitmap.width / 2.0) +
               Math.sin(a) * (this.m_dimBitmap.width / 2.0)) / 2.0);

            this.m_iCenterY = (int)(128.0 - ((this.m_dimBitmap.height / 2.0) +
               Math.sin(b) * (this.m_dimBitmap.height / 2.0)) / 2.0);

            a += 0.04846F;
            b += 0.06145F;
         }

         for (int y = 0; y < this.m_dimBitmap.height; ++y) {
            int idx = y * this.m_dimBitmap.width;
            int phongIndex = (y / 2 + this.m_iCenterY) * 256 + this.m_iCenterX;

            for (int x = 0; x < this.m_dimBitmap.width; ++x) {
               int base = this.m_rawColor[idx];
               int highlight = this.m_rawPhong[
                  (phongIndex + x/2 + this.m_offsetBump[idx]) & 0xFFFF
               ];

               if (highlight != 0) {
                  int r = (base & 0xFF0000) + (highlight & 0xFF0000);
                  int g = (base & 0x00FF00) + (highlight & 0x00FF00);
                  int b2 = (base & 0x0000FF) + (highlight & 0x0000FF);

                  if (r > 0xFF0000) r = 0xFF0000;
                  if (g > 0x00FF00) g = 0x00FF00;
                  if (b2 > 0x0000FF) b2 = 0x0000FF;

                  this.m_bitmap[idx] = r | g | b2;
               } else {
                  this.m_bitmap[idx] = base;
               }

               idx++;
            }
         }

         this.paint(this.getGraphics());

         if (--garbageCounter < 0) {
            System.gc();
            garbageCounter = this.m_garbage;
         }

         if (this.m_sleep > 0 && this.m_animator != null) {
            try {
               Thread.sleep(this.m_sleep);
            } catch (InterruptedException e) {
               this.stop();
               return;
            }
         }
      }
   }

   // Modern mouse movement handler
   private void handleMouseMove(MouseEvent e) {
      m_bMouseMove = true;

      if (m_dimBitmap != null && m_dimWindow != null) {
         m_iCenterX = 128 - e.getX() * m_dimBitmap.width / m_dimWindow.width / 2;
         m_iCenterY = 128 - e.getY() * m_dimBitmap.height / m_dimWindow.height / 2;
      }
   }

   public void init() {

      this.m_dimWindow = new Dimension(this.size().width, this.size().height);
      this.resize(this.m_dimWindow);
      this.m_colormodel = new DirectColorModel(24, 16711680, 65280, 255);

      this.setFocusable(true);
      this.requestFocusInWindow();

      this.addMouseMotionListener(new MouseMotionListener() {
         @Override
         public void mouseMoved(MouseEvent e) {
            handleMouseMove(e);
         }

         @Override
         public void mouseDragged(MouseEvent e) {
            handleMouseMove(e);
         }
      });

      this.addMouseListener(new MouseListener() {
         @Override public void mouseEntered(MouseEvent e) {}

         @Override
         public void mouseExited(MouseEvent e) {
            m_bMouseMove = false;
         }

         @Override public void mousePressed(MouseEvent e) {}
         @Override public void mouseReleased(MouseEvent e) {}
         @Override public void mouseClicked(MouseEvent e) {}
      });
   }
}