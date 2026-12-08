import os,re,glob
from parts import STATUS,GEST,nav
def sprite():
    out=[]
    for p in sorted(glob.glob(os.path.join("..","icons","*.svg"))):
        name=os.path.basename(p)[:-4]
        s=open(p).read()
        inner=re.sub(r'^.*?<svg[^>]*>','',s,flags=re.S)
        inner=re.sub(r'</svg>.*$','',inner,flags=re.S).strip()
        out.append(f'<symbol id="i-{name}" viewBox="0 0 24 24">{inner}</symbol>')
    return '<svg xmlns="http://www.w3.org/2000/svg" style="display:none">'+''.join(out)+'</svg>'
def expand(body, lang="ar"):
    body=body.replace("{{STATUS}}",STATUS).replace("{{GEST}}",GEST)
    body=re.sub(r"\{\{NAV (\w+)\}\}",lambda m:nav(m.group(1),lang),body)
    return body
def page(body, lang="ar"):
    d="ltr" if lang=="en" else "rtl"
    return f'''<!doctype html><html dir="{d}" lang="{lang}"><head><meta charset="utf-8">
<link rel="stylesheet" href="../base.css"></head><body>
{sprite()}
{body}
</body></html>'''
os.makedirs("build",exist_ok=True)
files=sorted(glob.glob("screens/*.html"))
for f in files:
    name=os.path.basename(f)[:-5]
    lang="en" if name.endswith("-en") else "ar"
    body=expand(open(f).read(),lang)
    open(f"build/{name}.html","w").write(page(body,lang))
    open(f"build/{name}-b.html","w").write(page(body.replace('class="screen ','class="screen scheme-b ',1)))
    open(f"build/{name}-solid.html","w").write(page(body.replace('class="screen ','class="screen solid ',1)))
print("built",[os.path.basename(f) for f in files])
