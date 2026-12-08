package ua.clinic.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ua.clinic.model.Appointment;

final class Mappers {

    private Mappers() {}

    static ObjectMapper create(DataFormat format) {
        ObjectMapper mapper = switch (format) {
            case JSON -> JsonMapper.builder().build();
            case YAML -> YAMLMapper.builder().build();
        };
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.addMixIn(Appointment.class, AppointmentMixin.class);
        return mapper;
    }
}