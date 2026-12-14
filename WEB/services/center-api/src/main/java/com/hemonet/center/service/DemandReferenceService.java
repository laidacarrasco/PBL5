package com.hemonet.center.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.hemonet.center.config.CenterProperties;
import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;

/**
 * Demanda media diaria de referencia de la provincia de este nodo, por componente y grupo.
 * Sale de data/demanda-referencia-2025.csv: transfusiones reales de 2025 (F01) repartidas por grupo
 * con las donaciones de 2025 (F16). Se sustituirá por las predicciones del servicio de IA.
 */
@Service
public class DemandReferenceService {

    private static final String FILE = "data/demanda-referencia-2025.csv";

    private final Map<Component, Map<BloodGroup, Double>> daily = new EnumMap<>(Component.class);

    public DemandReferenceService(CenterProperties center) {
        load(center.province());
    }

    /** Unidades al día que se transfunden de media en la provincia (0 si no hay dato). */
    public double dailyDemand(Component component, BloodGroup group) {
        return daily.getOrDefault(component, Map.of()).getOrDefault(group, 0.0);
    }

    private void load(String province) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                new ClassPathResource(FILE).getInputStream(), StandardCharsets.UTF_8))) {
            in.lines()
                    .filter(line -> !line.startsWith("#") && !line.startsWith("provincia;"))
                    .map(line -> line.split(";"))
                    .filter(cols -> cols[0].equals(province))
                    .forEach(cols -> daily
                            .computeIfAbsent(Component.valueOf(cols[1]), c -> new EnumMap<>(BloodGroup.class))
                            .put(BloodGroup.valueOf(cols[2]), Double.parseDouble(cols[3])));
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede leer " + FILE, e);
        }
        if (daily.isEmpty()) {
            throw new IllegalStateException("No hay demanda de referencia para la provincia '" + province + "'");
        }
    }
}
