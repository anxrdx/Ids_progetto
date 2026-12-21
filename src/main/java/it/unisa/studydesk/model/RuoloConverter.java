package it.unisa.studydesk.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Salva il Ruolo come testo nella colonna VARCHAR "ruolo".
 * Serve perché con @Enumerated(EnumType.STRING) Hibernate, su MySQL, si aspetterebbe
 * una colonna di tipo ENUM e la validazione dello schema fallirebbe.
 */
@Converter(autoApply = true)
public class RuoloConverter implements AttributeConverter<Ruolo, String> {

    @Override
    public String convertToDatabaseColumn(Ruolo ruolo) {
        return ruolo == null ? null : ruolo.name();
    }

    @Override
    public Ruolo convertToEntityAttribute(String valore) {
        return valore == null ? null : Ruolo.valueOf(valore);
    }
}
