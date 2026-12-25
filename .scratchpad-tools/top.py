# lists windows; top.py <title part> raises it
import sys
from Xlib import X,display
d=display.Display(':77');r=d.screen().root
def walk(w,dep=0):
    for c in w.query_tree().children:
        try:
            n=c.get_wm_name();a=c.get_attributes();g=c.get_geometry()
            if a.map_state and n and g.width>50:
                if len(sys.argv)>1 and sys.argv[1] in str(n):(c.configure(stack_mode=X.Above),d.sync(),c.set_input_focus(X.RevertToParent,X.CurrentTime))
                print(dep,n,g.x,g.y,g.width,g.height)
        except Exception as e:pass
        if dep<1:walk(c,dep+1)
walk(r);d.sync()
