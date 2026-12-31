package tn.esprit.speakup.analysis.moteur;

/**
 * Un mot entendu par le moteur vocal.
 * debut, fin : en secondes. confiance : de 0 (mot mal compris) a 1 (mot tres clair).
 */
public record Mot(String texte, double debut, double fin, double confiance) {
}
