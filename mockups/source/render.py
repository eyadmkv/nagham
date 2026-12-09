import subprocess,glob,os,sys
files=sorted(glob.glob("build/[0-9]*.html"))
os.makedirs("../screens",exist_ok=True)
for f in files:
    name=os.path.basename(f)[:-5]
    out=os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "screens", name + ".png")
    subprocess.run(["google-chrome","--headless=new","--disable-gpu","--hide-scrollbars","--no-sandbox",
        "--force-device-scale-factor=3","--window-size=360,780",f"--screenshot={out}",
        "file://"+os.path.abspath(f)],capture_output=True)
    from PIL import Image
    print(name, Image.open(out).size)
