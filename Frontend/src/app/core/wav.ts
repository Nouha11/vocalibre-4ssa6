// Le navigateur enregistre la voix en webm. Le moteur d'analyse attend du WAV :
// une seule voie (mono), 16 000 mesures par seconde, 2 octets par mesure.
const FREQUENCE = 16000;

export async function versWav(son: Blob): Promise<Blob> {
  const contexte = new AudioContext();
  try {
    const decode = await contexte.decodeAudioData(await son.arrayBuffer());
    // Un contexte "hors ligne" recalcule tout le son en mono 16 kHz, sans le jouer
    const calcul = new OfflineAudioContext(1, Math.max(1, Math.ceil(decode.duration * FREQUENCE)), FREQUENCE);
    const source = calcul.createBufferSource();
    source.buffer = decode;
    source.connect(calcul.destination);
    source.start();
    return ecrireWav((await calcul.startRendering()).getChannelData(0));
  } finally {
    contexte.close();
  }
}

// Un fichier WAV = 44 octets d'en-tete, puis les mesures du son
function ecrireWav(mesures: Float32Array): Blob {
  const vue = new DataView(new ArrayBuffer(44 + mesures.length * 2));
  const texte = (position: number, mot: string) =>
    [...mot].forEach((lettre, i) => vue.setUint8(position + i, lettre.charCodeAt(0)));

  texte(0, 'RIFF');
  vue.setUint32(4, 36 + mesures.length * 2, true);
  texte(8, 'WAVEfmt ');
  vue.setUint32(16, 16, true); // taille de la description
  vue.setUint16(20, 1, true); // 1 = son non compresse
  vue.setUint16(22, 1, true); // mono
  vue.setUint32(24, FREQUENCE, true);
  vue.setUint32(28, FREQUENCE * 2, true); // octets par seconde
  vue.setUint16(32, 2, true); // octets par mesure
  vue.setUint16(34, 16, true); // bits par mesure
  texte(36, 'data');
  vue.setUint32(40, mesures.length * 2, true);
  mesures.forEach((m, i) => vue.setInt16(44 + i * 2, Math.max(-1, Math.min(1, m)) * 32767, true));
  return new Blob([vue.buffer], { type: 'audio/wav' });
}
