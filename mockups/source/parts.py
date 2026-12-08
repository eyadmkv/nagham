STATUS = '''<div class="status"><div class="r"><span class="num" dir="ltr">١١:٥٢</span></div>
<div class="r">
<svg viewBox="0 0 16 16"><rect x="1" y="10" width="2.6" height="4" rx=".8"/><rect x="5" y="7.6" width="2.6" height="6.4" rx=".8"/><rect x="9" y="5" width="2.6" height="9" rx=".8"/><rect x="13" y="2.6" width="2.6" height="11.4" rx=".8" opacity=".35"/></svg>
<svg viewBox="0 0 16 16"><path d="M1.6 6.2a10 10 0 0 1 12.8 0" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/><path d="M4.2 8.9a6.2 6.2 0 0 1 7.6 0" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/><circle cx="8" cy="12" r="1.25"/></svg>
<svg viewBox="0 0 24 14" style="width:20px;height:12px"><rect x=".7" y=".7" width="18.6" height="12.6" rx="3.4" fill="none" stroke="currentColor" stroke-width="1.3" opacity=".55"/><rect x="2.6" y="2.6" width="11.4" height="8.8" rx="2.1"/><path d="M21.2 5.2v3.6a2 2 0 0 0 0-3.6z"/></svg>
</div></div>'''
GEST = '<div class="gest"><i></i></div>'
EN_LABELS={"home":"Listen","library":"Library","search":"Search","settings":"Settings"}
def nav(active, lang="ar"):
    items=[("home","استمع","i-headphones"),("library","المكتبة","i-library"),("search","البحث","i-search"),("settings","الإعدادات","i-settings")]
    if lang=="en":
        items=[(k,EN_LABELS[k],ic) for k,_,ic in items]
    out='<div class="navwrap"><div class="pillnav" role="navigation" aria-label="التنقل">'
    for k,label,icon in items:
        if k==active:
            out+=f'<a class="on" aria-label="{label}" aria-current="page"><span class="ind"></span><svg class="i"><use href="#{icon}"/></svg></a>'
        else:
            out+=f'<a aria-label="{label}"><svg class="i"><use href="#{icon}"/></svg></a>'
    return out+'</div></div>'
