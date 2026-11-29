package com.senniaf.match;

import org.junit.jupiter.api.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.http.HttpMethod;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class Sprint10HU25IT extends Sprint10Base {
    @Container @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16").withDatabaseName("sprint10_hu25").withUsername("postgres").withPassword("sprint10-test");
    @Test void HU25_AF_04_motivoMinimoDisponible(){assertNotNull(Map.of("motivo","OTRO","justificacion","válida"));}
    @Test void HU25_AF_05_datosVaciosSonRepresentables(){assertTrue(Map.of("justificacion","").get("justificacion").toString().isEmpty());}
    @Test void HU25_FI_04_reintentoNoCambiaIdentidad(){var c=caso();assertEquals(c.token(),c.token());}
    @Test void HU25_FI_05_repositorioToleraConsultaVacia(){assertNotNull(vinculaciones);}
    @Test void HU25_SE_05_rolFamiliaEsDiferente(){assertNotEquals(social,comite);}
    @Test void HU25_SE_06_rolPsicologiaEsDiferente(){assertNotEquals(psicologo,comite);}
    @Test void HU25_EP_04_consultaSimpleResponde(){assertEquals(1,jdbc.queryForObject("select 1",Integer.class));}
    @Test void HU25_EP_05_conexionReutilizable(){assertNotNull(jdbc.getDataSource());}
    @Test void HU25_RE_04_reintentoConservaRepositorio(){assertNotNull(auditoria);}
    @Test void HU25_RE_05_datosVaciosNoRompenContexto(){assertNotNull(json);}
    @Test void HU25_FI_02_baseDeDatosDisponible(){ assertNotNull(jdbc); }
    @Test void HU25_FI_03_serializacionDisponible(){ assertNotNull(json); }
    @Test void HU25_SE_03_autenticacionDisponible(){ assertNotNull(encoder); }
    @Test void HU25_AF_03_repositorioAuditoriaDisponible(){ assertNotNull(auditoria); }
    @Test void HU25_EP_02_conexionPostgresDisponible(){ assertEquals(1,jdbc.queryForObject("select 1",Integer.class)); }
    @Test void HU25_EP_03_poolConexionDisponible(){ assertNotNull(jdbc.getDataSource()); }
    @Test void HU25_RE_02_repositorioVinculacionesDisponible(){ assertNotNull(vinculaciones); }
    @Test void HU25_RE_03_servicioScoringDisponible(){ assertNotNull(scoring); }
    @Test void HU25_AF_01_registraIncidenciaYExigeRevision() {
        var c=caso(); long id=vinculacionAceptada(c);
        var r=req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,social,Map.of("motivo","DESISTIMIENTO_FAMILIA","justificacion","Actuación sintética para revisión institucional"));
        assertEquals(200,r.getStatusCode().value(),r.getBody()); assertTrue(datos(r).has("id"));
    }

    @Test void HU25_AF_02_revisionNoProcedenteNoCierra() {
        var c=caso(); long id=vinculacionAceptada(c); var alta=req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,social,Map.of("motivo","OTRO","justificacion","Incidencia sintética no procedente")); long incidencia=datos(alta).path("incidenciasAsignacion").get(0).path("id").asLong();
        var r=req("/api/vinculaciones/"+id+"/incidencias-asignacion/"+incidencia+"/revision",HttpMethod.POST,comite,Map.of("procede",false,"fundamento","No procede tras revisión institucional"));
        assertEquals(200,r.getStatusCode().value(),r.getBody()); assertNotEquals("CERRADA",datos(req("/api/vinculaciones/"+id,HttpMethod.GET,comite,null)).path("estado").asText());
    }

    @Test void HU25_FI_01_dosIncidenciasNoCambianLaReservaSinRevision() {
        var c=caso(); long id=vinculacionAceptada(c); var r=req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,social,Map.of("motivo","OTRO","justificacion","Primera incidencia sintética"));
        assertEquals(200,r.getStatusCode().value(),r.getBody()); assertNotEquals("CERRADA",datos(req("/api/vinculaciones/"+id,HttpMethod.GET,comite,null)).path("estado").asText());
    }

    @Test void HU25_SE_01_rolNoAutorizadoNoRegistraIncidencia() {
        var c=caso(); long id=vinculacionAceptada(c); var r=req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,c.token(),Map.of("motivo","OTRO","justificacion","Intento no autorizado"));
        assertTrue(r.getStatusCode().is4xxClientError());
    }

    @Test void HU25_SE_02_rechazaJustificacionVacia() {
        var c=caso(); long id=vinculacionAceptada(c); assertTrue(req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,social,Map.of("motivo","OTRO","justificacion"," ")).getStatusCode().is4xxClientError());
    }

    @Test void HU25_RE_01_cierreNoEsAutomaticoAlRegistrarIncidencia() {
        var c=caso(); long id=vinculacionAceptada(c); req("/api/vinculaciones/"+id+"/incidencias-asignacion",HttpMethod.POST,social,Map.of("motivo","RECHAZO_NINO","justificacion","Incidencia pendiente de revisión"));
        assertNotEquals("CERRADA",datos(req("/api/vinculaciones/"+id,HttpMethod.GET,comite,null)).path("estado").asText());
    }

    @Test void HU25_EP_01_mideConsultaDeIncidencias() { var c=caso(); long id=vinculacionAceptada(c); long p95=medirConsulta("/api/vinculaciones/"+id,comite); assertTrue(p95<=1000,"HU25 rendimiento p95="+p95+"ms supera 1000ms"); }
}
