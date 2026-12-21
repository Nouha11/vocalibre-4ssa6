package tn.esprit.spring.objectifservice.dto;

import tn.esprit.spring.objectifservice.entity.ObjectifCertification;

/** Un objectif enrichi avec sa regle (certification-service) et son parcours (content-service). */
public record ObjectifDetail(ObjectifCertification objectif, RegleDto regle, ParcoursDto parcours) {
}
