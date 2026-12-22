package it.unisa.studydesk.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Traduce StatoPrenotazione nel testo del database ("In attesa di check-in", ...)
 * e viceversa. Con autoApply = true vale per tutti i campi di tipo StatoPrenotazione:
 * nelle Entity non va messo @Enumerated.
 */
@Converter(autoApply = true)
public class StatoPrenotazioneConverter implements AttributeConverter<StatoPrenotazione, String> {

    @Override
    public String convertToDatabaseColumn(StatoPrenotazione stato) {
        return stato == null ? null : stato.getValore();
    }

    @Override
    public StatoPrenotazione convertToEntityAttribute(String valore) {
        return valore == null ? null : StatoPrenotazione.fromValore(valore);
    }
}
