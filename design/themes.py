from pathlib import Path
root=Path(__file__).resolve().parents[1]/'app/src/main'
res=root/'res'
# Label, English, page, icon, value, description, track reference, 5h, 7d, heading, button, button text
themes=[['暮光玻璃', 'Dusk', '313355', '414265', 'FFFBFF', 'EAE7F9', '747493', 'FFF5EA', 'FFD0EB', 'FFFFFF', 'F5EBFF', '342E54'],
    ['潮汐青', 'Lagoon', '0E3545', '174956', 'F1FFFF', 'C3F4F6', '537480', '70FFEA', 'A9DEFF', 'FFFFFF', '9AF5EE', '10333C'],
    ['莫兰迪', 'Morandi', 'F1F0EC', 'E4E5DF', '303B36', '414D46', 'C8CEC7', '668575', '70869B', '303B36', '465F51', 'FFFFFF'],
    ['月白', 'Pearl', 'DFE1EC', 'E2E4F1', '1F263E', '424B66', 'B7BBCC', '315B92', '704683', 'FFFFFF', '343D61', 'FBFAFF']]
outer='M49.7,19.5 A22,22 0,1 0,54 32'
inner='M34.1,21.2 A11,11 0,1 0,43 32'
def rings(a,b):
    return ''.join(f'<path android:strokeColor="#{c}" android:strokeWidth="6" android:strokeLineCap="round" android:fillColor="#00000000" android:pathData="{d}"/>' for c,d in ((a,outer),(b,inner)))
def vector(bg,a,b,masked=False):
    v=108 if masked else 64
    base=f'<path android:fillColor="#{bg}" android:pathData="M16,0H48Q64,0 64,16V48Q64,64 48,64H16Q0,64 0,48V16Q0,0 16,0"/>'
    content=(f'<group android:translateX="22" android:translateY="22">{rings(a,b)}</group>' if masked else base+rings(a,b))
    return f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{v}dp" android:height="{v}dp" android:viewportWidth="{v}" android:viewportHeight="{v}">{content}</vector>\n'
# Android uses AARRGGBB. Each panel composites over the local launcher's wallpaper.
surfaces=[
    ('C9343950','BF2B2248','26223F','38FFFEFF'),
    ('C907525F','C9042E40','0B2B36','38FFFEFF'),
    ('FFE4E5DF','FFE4E5DF','F1F0EC','FFC8CEC7'),
    ('D9F8FBFF','BDE5E8F9','2B2C47','2D273357')]
def surface(start,end,radius):
    return f'''<shape xmlns:android="http://schemas.android.com/apk/res/android">
  <gradient android:angle="315" android:startColor="#{start}" android:endColor="#{end}"/>
  <stroke android:width="1dp" android:color="#59FFFFFF"/>
  <corners android:radius="{radius}dp"/>
</shape>
'''
def generate():
    rows=[]
    for i,(t,config) in enumerate(zip(themes,surfaces)):
        start,end,base,track=config
        zh,name,page,panel,num,detail,_,a,b,ink,button,on=t
        suffix='_'+str(i) if i else ''
        for stem,radius in [('mini',15),('panel',22)]:
            (res/f'drawable/{stem}{suffix}.xml').write_text(surface(start,end,radius))
        (res/f'drawable/mark{suffix}.xml').write_text(vector(panel,a,b))
        for stem,path in [('clock','M18,10 A8,8 0,1 1,2 10 A8,8 0,1 1,18 10 M10,5.4V10L13.2,11.8'),
                          ('calendar','M5,4H15Q17.4,4 17.4,6.4V15Q17.4,17.6 15,17.6H5Q2.6,17.6 2.6,15V6.4Q2.6,4 5,4Z M6,2V6 M14,2V6 M3,8.6H17')]:
            (res/f'drawable/{stem}{suffix}.xml').write_text(f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="12dp" android:height="12dp" android:viewportWidth="20" android:viewportHeight="20"><path android:strokeColor="#{detail}" android:fillColor="#00000000" android:strokeWidth="1.55" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{path}"/></vector>')
        for stem,w,h,color,stroke,path in [
            ('smile',24,24,num,1.65,'M22.1,12 A10.1,10.1 0,1 1,1.9 12 A10.1,10.1 0,1 1,22.1 12 Z M8.65,9.5V10.2 M15.35,9.5V10.2 M7.8,14.15 C9.6,17.65 14.4,17.65 16.2,14.15'),
            ('dashes',25,6,detail,1.6,'M1,3H6 M10,3H15 M19,3H24')]:
            (res/f'drawable/{stem}{suffix}.xml').write_text(
                f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{w}dp" android:height="{h}dp" android:viewportWidth="{w}" android:viewportHeight="{h}">'
                f'<path android:strokeColor="#{color}" android:fillColor="#00000000" android:strokeWidth="{stroke}" android:strokeLineCap="round" android:pathData="{path}"/></vector>')
        args=[f'"{name}"']+[f'R.drawable.{stem}{suffix}' for stem in ['mark','panel','mini','clock','calendar','smile','dashes']]
        args+=['0xff'+v for v in [base,panel,num,detail,a,b,button,on]]+['0x'+track]
        rows.append('        new Palette('+', '.join(args)+')')
    # Launcher artwork is a standalone resource, independent of themes.
    path=root/'java/local/yuqi/quota/Palette.java'
    path.write_text((Path(__file__).with_name('Palette.java.in')).read_text().replace('/*PALETTES*/',',\n'.join(rows)))
if __name__=='__main__':generate()
