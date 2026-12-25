import aud,sys,os
# WAV -> mono OGG Vorbis: blender -b --python mod/jura/assets-src/encode_sounds.py -- <wav aplankas> mod/jura/src/main/resources/assets/jura/sounds
d,o=sys.argv[-2:]
os.makedirs(o,exist_ok=True)
for f in os.listdir(d):
    if f.endswith('.wav'):
        aud.Sound(os.path.join(d,f)).write(os.path.join(o,f[:-4]+'.ogg'),aud.RATE_44100,aud.CHANNELS_MONO,aud.FORMAT_S16,aud.CONTAINER_OGG,aud.CODEC_VORBIS,96000)
