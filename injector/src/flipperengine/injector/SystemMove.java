package flipperengine.injector;

import java.awt.Component;
import java.awt.Window;
import java.lang.reflect.Method;

/**
 * Asks the desktop to move the window, as it does for windows with a title bar. The window then follows the mouse even while this program is busy
 * drawing. Java has no public way to ask for that, so everything here may be missing and the caller must be able to move the window itself.
 */
final class SystemMove {
   private static final int CLIENT_MESSAGE = 33;
   private static final long TO_WINDOW_MANAGER = 0x180000L;
   private static final int MOVE = 8;

   private SystemMove() {
   }

   static boolean start(Window window, int x, int y) {
      try {
         Class<?> toolkit = Class.forName("sun.awt.X11.XToolkit");
         if (!toolkit.isInstance(window.getToolkit())) {
            return false;
         }

         Class<?> atoms = Class.forName("sun.awt.X11.XAtom");
         Class<?> xlib = Class.forName("sun.awt.X11.XlibWrapper");
         Class<?> message = Class.forName("sun.awt.X11.XClientMessageEvent");
         long display = (long)open(toolkit, "getDisplay").invoke(null);
         long root = (long)open(toolkit, "getDefaultRootWindow").invoke(null);
         Object request = open(atoms, "get", String.class).invoke(null, "_NET_WM_MOVERESIZE");
         Object supported = open(atoms, "get", String.class).invoke(null, "_NET_SUPPORTED");
         boolean known = false;

         for (Object atom : (Object[])open(atoms, "getAtomListProperty", long.class).invoke(supported, root)) {
            known |= request.equals(atom);
         }

         if (!known) {
            return false;
         }

         Class<?> accessor = Class.forName("sun.awt.AWTAccessor");
         Object components = open(accessor, "getComponentAccessor").invoke(null);
         Object peer = open(Class.forName("sun.awt.AWTAccessor$ComponentAccessor"), "getPeer", Component.class).invoke(components, window);
         long id = (long)open(Class.forName("sun.awt.X11.XBaseWindow"), "getWindow").invoke(peer);
         long type = (long)open(atoms, "getAtom").invoke(request);
         open(toolkit, "awtLock").invoke(null);

         try {
            // Java holds the pointer while a button is down; the desktop needs it now.
            open(xlib, "XUngrabPointer", long.class, long.class).invoke(null, display, 0L);
            Object event = message.getConstructor().newInstance();

            try {
               open(message, "set_type", int.class).invoke(event, CLIENT_MESSAGE);
               open(message, "set_window", long.class).invoke(event, id);
               open(message, "set_message_type", long.class).invoke(event, type);
               open(message, "set_format", int.class).invoke(event, 32);
               Method data = open(message, "set_data", int.class, long.class);
               long[] values = {x, y, MOVE, 1, 1};

               for (int i = 0; i < values.length; i++) {
                  data.invoke(event, i, values[i]);
               }

               long pointer = (long)open(message, "getPData").invoke(event);
               open(xlib, "XSendEvent", long.class, long.class, boolean.class, long.class, long.class)
                  .invoke(null, display, root, false, TO_WINDOW_MANAGER, pointer);
               open(xlib, "XFlush", long.class).invoke(null, display);
            } finally {
               open(message, "dispose").invoke(event);
            }
         } finally {
            open(toolkit, "awtUnlock").invoke(null);
         }

         return true;
      } catch (ReflectiveOperationException | RuntimeException e) {
         if (Boolean.getBoolean("flipper.debug")) {
            e.printStackTrace();
         }

         return false;
      }
   }

   private static Method open(Class<?> owner, String name, Class<?>... types) throws NoSuchMethodException {
      for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
         try {
            Method method = type.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method;
         } catch (NoSuchMethodException e) {
            // Look in the parent.
         }
      }

      throw new NoSuchMethodException(owner.getName() + "." + name);
   }
}
