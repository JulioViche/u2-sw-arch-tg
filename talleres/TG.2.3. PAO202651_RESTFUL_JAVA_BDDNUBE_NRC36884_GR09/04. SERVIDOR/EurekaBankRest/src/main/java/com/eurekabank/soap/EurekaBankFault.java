package com.eurekabank.soap;

import jakarta.xml.ws.WebFault;

@WebFault(name = "EurekaBankFault", targetNamespace = EurekaBankEndpoint.NAMESPACE)
public class EurekaBankFault extends Exception {
    private final Detalle faultInfo;

    public EurekaBankFault(String mensaje, Detalle faultInfo) {
        super(mensaje);
        this.faultInfo = faultInfo;
    }

    public EurekaBankFault(String mensaje, Detalle faultInfo, Throwable causa) {
        super(mensaje, causa);
        this.faultInfo = faultInfo;
    }

    static EurekaBankFault de(String codigo, String mensaje) {
        var detalle = new Detalle();
        detalle.codigo = codigo;
        detalle.mensaje = mensaje;
        return new EurekaBankFault(mensaje, detalle);
    }

    public Detalle getFaultInfo() {
        return faultInfo;
    }

    public static class Detalle {
        public String codigo;
        public String mensaje;
    }
}
