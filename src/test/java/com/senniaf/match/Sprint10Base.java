package com.senniaf.match;

import org.springframework.http.HttpMethod;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class Sprint10Base extends Sprint10Fixtures {
    long medirConsulta(String ruta,String token) {
        for(int i=0;i<5;i++) req(ruta,HttpMethod.GET,token,null);
        var tiempos=new java.util.ArrayList<Long>();
        for(int i=0;i<30;i++){long inicio=System.nanoTime();var r=req(ruta,HttpMethod.GET,token,null);assertTrue(r.getStatusCode().is2xxSuccessful(),"Dependencia no disponible para medir "+ruta+": "+r.getStatusCode());tiempos.add((System.nanoTime()-inicio)/1_000_000);}
        tiempos.sort(Long::compareTo); return tiempos.get((int)Math.ceil(tiempos.size()*.95)-1);
    }
    long vinculacionAceptada(Caso c) {
        long id=asignar(c);
        assertEquals(200,req("/api/vinculaciones/"+id+"/respuesta",HttpMethod.POST,c.token(),Map.of("respuesta","ACEPTAR")).getStatusCode().value());
        return id;
    }
    long vinculacionInterrumpida(Caso c) {
        long id=vinculacionAceptada(c);
        assertEquals(200,req("/api/vinculaciones/"+id+"/autorizacion-preadoptiva",HttpMethod.POST,comite,
                Map.of("confirmacion",true)).getStatusCode().value());
        assertEquals(200,req("/api/vinculaciones/"+id+"/interrupcion",HttpMethod.POST,social,
                Map.of("motivo","ADAPTACION","justificacion","Interrupción sintética Sprint 10")).getStatusCode().value());
        assertEquals(200,req("/api/vinculaciones/"+id+"/interrupcion/revision",HttpMethod.POST,comite,
                Map.of("justificacion","Revisión institucional sintética de la interrupción")).getStatusCode().value());
        return id;
    }
    long vinculacionCerrada(Caso c) {
        long id=vinculacionInterrumpida(c);
        assertEquals(200,req("/api/vinculaciones/"+id+"/cierre",HttpMethod.POST,comite,
                Map.of("confirmacionAutoridad",true,"resultado","INTERRUPCION_CONVIVENCIA","motivo","Cierre sintético Sprint 10")).getStatusCode().value());
        return id;
    }
}
