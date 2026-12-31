package tn.esprit.speakup.analysis.moteur;

import java.util.List;

/** Resultat de la reconnaissance vocale : le texte, les mots avec leur position, et le son lui-meme. */
public record Ecoute(String texte, List<Mot> mots, float[] son, int frequence) {
}
