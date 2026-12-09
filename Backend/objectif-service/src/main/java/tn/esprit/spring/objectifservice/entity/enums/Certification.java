package tn.esprit.spring.objectifservice.entity.enums;

/** Certifications preparees, avec la langue qu'elles evaluent. */
public enum Certification {
    DELF(Langue.FR),
    DALF(Langue.FR),
    TCF(Langue.FR),
    CAMBRIDGE(Langue.EN),
    IELTS(Langue.EN),
    TOEFL(Langue.EN);

    private final Langue langue;

    Certification(Langue langue) {
        this.langue = langue;
    }

    public Langue getLangue() {
        return langue;
    }
}
