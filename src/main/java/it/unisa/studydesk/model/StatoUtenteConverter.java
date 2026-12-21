package it.unisa.studydesk.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Traduce StatoUtente nel testo del database ("Attivo", "Bloccato", "Disattivato")
 * e viceversa. Con autoApply = true vale per tutti i campi di tipo StatoUtente:
 * nelle Entity non va messo @Enumerated.
 */
@Converter(autoApply = true)
public class StatoUtenteConverter implements AttributeConverter<StatoUtente, String> {

    @Override
    public String convertToDatabaseColumn(StatoUtente stato) {
        return stato == null ? null : stato.getValore();
    }

    @Override
    public StatoUtente convertToEntityAttribute(String valore) {
        return valore == null ? null : StatoUtente.fromValore(valore);
    }
}
