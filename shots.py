import subprocess as sp,re,time,os,glob
os.makedirs('shots',exist_ok=True)
pkg=re.search(r'applicationId = "(.+?)"',open('app/build.gradle.kts').read()).group(1)
def a(*x): return sp.run(['adb',*x],capture_output=True)
def shot(n): open(f'shots/{n}.png','wb').write(a('exec-out','screencap','-p').stdout)
def tree():
    for _ in range(4):
        a('shell','uiautomator','dump','/sdcard/u.xml');t=a('exec-out','cat','/sdcard/u.xml').stdout.decode('utf8','ignore')
        if pkg in t: return t
        time.sleep(1)
    return t
def tap(id=None,text=None,wait=1.3,n=0):
    t=tree();k=f'resource-id="{pkg}:id/{id}"' if id else f'text="{text}'
    m=[x for x in re.findall(r'<node[^>]*>',t) if k in x]
    if len(m)<=n: print('YOK',id,text);return False
    b=list(map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',m[n]).groups()))
    a('shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2));time.sleep(wait);return True
def swipe(x1,y1,x2,y2,ms=180): a('shell','input','swipe',*map(str,(x1,y1,x2,y2,ms)));time.sleep(1.2)
print(a('install','-r',glob.glob('app/build/outputs/apk/debug/*.apk')[0]).stdout)
a('logcat','-c')
def start(): a('shell','am','start','-n',f'{pkg}/.SplashActivity')
start();time.sleep(8);a('shell','am','force-stop',pkg);start()
for i in range(3): time.sleep(.45);shot(f'00_splash{i}')
time.sleep(4);shot('01_main')
swipe(500,1700,500,500,400);shot('02_list');swipe(500,500,500,1700,300)
tap('cardRandom',wait=2);shot('03_front');tap('cardContainer');shot('04_back')
tap('btnBookmark');shot('05_saved')
t=tree();m=[x for x in re.findall(r'<node[^>]*>',t) if 'btnMarkKnown"' in x]
def mark(id,name):
    t=tree();b=re.search(r'id/'+id+r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t)
    b=list(map(int,b.groups()));sp.Popen(['adb','shell','input','tap',str((b[0]+b[2])//2),str((b[1]+b[3])//2)])
    for i in range(3): shot(f'{name}{i}')
    time.sleep(1.2)
mark('btnMarkKnown','06_known');mark('btnMarkUnknown','07_unknown')
for _ in range(4): tap('btnMarkKnown')
swipe(850,1100,150,1100);shot('08_swiped')
tap('btnShuffle');shot('09_ordered')
a('shell','settings','put','system','accelerometer_rotation','0');tap('btnNext');tap('btnNext')
a('shell','settings','put','system','user_rotation','1');time.sleep(3);shot('10_rotated');a('shell','settings','put','system','user_rotation','0');time.sleep(2);shot('11_back')
tap('btnReset');shot('12_dialog');a('shell','input','keyevent','4');time.sleep(1)
a('shell','input','keyevent','4');time.sleep(2);shot('13_main2')
tap('btnModeUnknown');shot('14_unknown_mode');tap('btnModeNormal')
tap('btnContact');shot('15_contact');a('shell','input','keyevent','4');time.sleep(1)
if pkg.endswith('quickcard'):
    for _ in range(3):
        swipe(500,1700,500,1000,400)
        if 'text="Osmanlı"' in tree(): break
    tap(text='Osmanlı"');shot('16_sub')
log=a('logcat','-d').stdout.decode('utf8','ignore');print(log[log.find('FATAL EXCEPTION')-200:][:4000] if 'FATAL EXCEPTION' in log else 'COKME YOK')
for i in range(3): print(a('shell','dumpsys','gfxinfo',pkg).stdout.decode()[:900]);break
