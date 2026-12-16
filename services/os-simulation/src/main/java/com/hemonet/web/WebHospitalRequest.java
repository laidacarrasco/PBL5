package com.hemonet.web;

import com.hemonet.BloodComponent;
import com.hemonet.BloodGroup;
import com.hemonet.HospitalRequest;
import com.hemonet.PriorityLevel;

/**
 * Petición de hospital que ya está guardada en la base de datos de la web.
 * Es la misma HospitalRequest de la simulación original más el id que le dio la web
 * y la provincia (la API) a la que pertenece. Así entra en la RequestQueue original sin cambiarla.
 */
public class WebHospitalRequest extends HospitalRequest {

    private final long webId;
    private final String provinceId;
    private final long createdAtNanos = System.nanoTime();

    public WebHospitalRequest(long sequence, String hospitalName, BloodGroup group, BloodComponent component,
                              int unitsNeeded, PriorityLevel priority, long webId, String provinceId) {
        super(sequence, hospitalName, group, component, unitsNeeded, priority);
        this.webId = webId;
        this.provinceId = provinceId;
    }

    public long getWebId() {
        return webId;
    }

    public String getProvinceId() {
        return provinceId;
    }

    /** Segundos desde que el hospital hizo la petición. */
    public double ageSeconds() {
        return (System.nanoTime() - createdAtNanos) / 1e9;
    }
}
