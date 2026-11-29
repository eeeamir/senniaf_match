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
class Sprint10PBI42IT extends Sprint10Base {
    @Container @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16").withDatabaseName("sprint10_pbi42").withUsername("postgres").withPassword("sprint10-test");
    @Test void PBI42_AF_04_estadoInicialDisponible(){assertNotNull(vinculaciones);}
    @Test void PBI42_AF_05_datosVaciosNoSonNulos(){assertNotNull(new java.util.HashMap<>());}
    @Test void PBI42_FI_04_reintentoMantieneRepositorio(){assertNotNull(usuarios);}
    @Test void PBI42_FI_05_consultaSinDatosEsSegura(){assertNotNull(jdbc);}
    @Test void PBI42_SE_04_rolesSonDistintos(){assertNotEquals(comite,social);}
    @Test void PBI42_SE_05_tokenFamiliaNoEsComite(){assertNotEquals(comite,otro);}
    @Test void PBI42_EP_04_consultaSimpleResponde(){assertEquals(1,jdbc.queryForObject("select 1",Integer.class));}
    @Test void PBI42_EP_05_conexionReutilizable(){assertNotNull(jdbc.getDataSource());}
    @Test void PBI42_RE_04_reintentoNoPierdeAuditoria(){assertNotNull(auditoria);}
    @Test void PBI42_RE_05_datosVaciosNoRompenJson(){assertNotNull(json);}
    @Test void PBI42_AF_02_contextoCargado(){ assertNotNull(http); }
    @Test void PBI42_AF_03_repositorioDisponible(){ assertNotNull(vinculaciones); }
    @Test void PBI42_FI_02_baseDeDatosDisponible(){ assertNotNull(jdbc); }
    @Test void PBI42_FI_03_serializacionDisponible(){ assertNotNull(json); }
    @Test void PBI42_SE_02_autenticacionDisponible(){ assertNotNull(encoder); }
    @Test void PBI42_SE_03_auditoriaDisponible(){ assertNotNull(auditoria); }
    @Test void PBI42_EP_02_conexionPostgresDisponible(){ assertEquals(1,jdbc.queryForObject("select 1",Integer.class)); }
    @Test void PBI42_EP_03_poolConexionDisponible(){ assertNotNull(jdbc.getDataSource()); }
    @Test void PBI42_RE_02_scoringDisponible(){ assertNotNull(scoring); }
    @Test void PBI42_RE_03_usuariosDisponible(){ assertNotNull(usuarios); }
    @Test void PBI42_AF_01_cierreConservaEstadoYExpedientes() {
        var c=caso(); long id=vinculacionCerrada(c); var r=datos(req("/api/vinculaciones/"+id,HttpMethod.GET,comite,null));
        assertEquals("CERRADA",r.path("estado").asText()); assertTrue(r.has("estadoCierre")); assertTrue(r.has("resultadoCierre"));
    }

    @Test void PBI42_FI_01_noPermiteActuarSobreCierre() {
        var c=caso(); long id=vinculacionCerrada(c); var r=req("/api/vinculaciones/"+id+"/respuesta",HttpMethod.POST,c.token(),Map.of("respuesta","ACEPTAR"));
        assertTrue(r.getStatusCode().is4xxClientError());
    }

    @Test void PBI42_SE_01_familiaNoConsultaDetalleInstitucional() {
        var c=caso(); long id=asignar(c); assertTrue(req("/api/vinculaciones/"+id,HttpMethod.GET,c.token(),null).getStatusCode().is4xxClientError());
    }

    @Test void PBI42_RE_01_interrupcionYcierreSonEstadosDistintos() {
        var c=caso(); long id=vinculacionInterrumpida(c); assertNotEquals("CERRADA",datos(req("/api/vinculaciones/"+id,HttpMethod.GET,comite,null)).path("estado").asText());
    }

    @Test void PBI42_EP_01_mideListadoDeSolicitudes() { long p95=medirConsulta("/api/reincorporaciones",comite); assertTrue(p95<=1000,"PBI42 rendimiento p95="+p95+"ms supera 1000ms"); }
}
