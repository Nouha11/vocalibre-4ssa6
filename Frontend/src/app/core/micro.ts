// Le microphone du navigateur : enregistrer la voix et mesurer son volume.
export class Micro {
  private flux: MediaStream | null = null;
  private contexte: AudioContext | null = null;
  private analyseur: AnalyserNode | null = null;
  private enregistreur: MediaRecorder | null = null;
  private echantillons = new Float32Array(1024);

  // Demande l'autorisation, puis branche le micro sur un analyseur de son
  async ouvrir(): Promise<void> {
    this.flux = await navigator.mediaDevices.getUserMedia({ audio: true });
    this.contexte = new AudioContext();
    this.analyseur = this.contexte.createAnalyser();
    this.analyseur.fftSize = this.echantillons.length;
    this.contexte.createMediaStreamSource(this.flux).connect(this.analyseur);
  }

  enregistrer(): void {
    this.enregistreur = new MediaRecorder(this.flux!);
    this.enregistreur.start();
  }

  // Volume de la voix maintenant, entre 0 (silence) et 1 (fort)
  niveau = (): number => {
    if (!this.analyseur) return 0;
    this.analyseur.getFloatTimeDomainData(this.echantillons);
    const carres = this.echantillons.reduce((somme, e) => somme + e * e, 0);
    return Math.min(1, Math.sqrt(carres / this.echantillons.length) * 7);
  };

  // Arrete l'enregistrement et rend le son
  arreter(): Promise<Blob> {
    return new Promise((ok) => {
      const morceaux: Blob[] = [];
      this.enregistreur!.ondataavailable = (e) => morceaux.push(e.data);
      this.enregistreur!.onstop = () => {
        this.fermer();
        ok(new Blob(morceaux, { type: 'audio/webm' }));
      };
      this.enregistreur!.stop();
    });
  }

  fermer(): void {
    this.flux?.getTracks().forEach((piste) => piste.stop());
    this.contexte?.close();
    this.flux = this.contexte = this.analyseur = null;
  }
}
