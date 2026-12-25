import sys,time,os
os.environ['DISPLAY']=':77'
from Xlib import X,display,XK
from Xlib.ext import xtest
d=display.Display()
def key(n,dn=.06):
    c=d.keysym_to_keycode(XK.string_to_keysym(n));xtest.fake_input(d,X.KeyPress,c);d.sync();time.sleep(dn);xtest.fake_input(d,X.KeyRelease,c);d.sync()
def move(x,y):xtest.fake_input(d,X.MotionNotify,x=x,y=y);d.sync()
def click(b=1):
    xtest.fake_input(d,X.ButtonPress,b);d.sync();time.sleep(.08);xtest.fake_input(d,X.ButtonRelease,b);d.sync()
for a in sys.argv[1:]:
    k,_,v=a.partition(':')
    if k=='key':key(v)
    elif k=='move':move(*map(int,v.split(',')))
    elif k=='click':
        if v:move(*map(int,v.split(',')));time.sleep(.15)
        click()
    elif k=='rclick':move(*map(int,v.split(',')));time.sleep(.15);click(3)
    elif k=='sleep':time.sleep(float(v))
    elif k=='shot':os.system(f'import -window root {v}')
