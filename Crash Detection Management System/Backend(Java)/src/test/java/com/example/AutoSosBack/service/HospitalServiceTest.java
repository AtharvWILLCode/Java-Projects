package com.example.AutoSosBack.service;

import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HospitalServiceTest {

    @Test
    void extractsEmailFromWebsiteWhenOsmEmailMissing() throws Exception {
        RestTemplate overpassRest = new RestTemplate();
        RestTemplate websiteRest = new RestTemplate();
        MockRestServiceServer overpassServer = MockRestServiceServer.createServer(overpassRest);
        MockRestServiceServer websiteServer = MockRestServiceServer.createServer(websiteRest);

        String overpassJson = """
                {
                  "elements": [
                    {
                      "type": "node",
                      "id": 101,
                      "lat": 18.5210,
                      "lon": 73.8570,
                      "tags": {
                        "name": "City Care Hospital",
                        "amenity": "hospital",
                        "phone": "+91-20-1234567",
                        "website": "https://citycarehospital.org",
                        "addr:street": "MG Road",
                        "addr:city": "Pune"
                      }
                    }
                  ]
                }
                """;

        String websiteHtml = """
                <html>
                  <body>
                    <img src="logo@2x.png" />
                    <a href="mailto:emergency@citycarehospital.org">Emergency Desk</a>
                    <p>General: info@citycarehospital.org</p>
                  </body>
                </html>
                """;

        overpassServer.expect(once(), requestTo("https://overpass-api.de/api/interpreter"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(overpassJson, MediaType.APPLICATION_JSON));

        websiteServer.expect(once(), requestTo("https://citycarehospital.org"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(websiteHtml, MediaType.TEXT_HTML));

        HospitalService service = new HospitalService(overpassRest, websiteRest);
        CrashEvent crash = new CrashEvent();
        crash.setLatitude(18.5204);
        crash.setLongitude(73.8567);

        HospitalAlertDTO alert = service.findNearestHospital(crash, List.of(new UserProfile()));

        assertEquals("City Care Hospital", alert.getHospitalName());
        assertEquals("emergency@citycarehospital.org", alert.getHospitalEmail());
        assertEquals("MG Road, Pune", alert.getHospitalAddress());
        assertEquals("+91-20-1234567", alert.getHospitalPhone());
        overpassServer.verify();
        websiteServer.verify();
    }

    @Test
    void picksNearestHospitalWithEmailWhenClosestHasNone() throws Exception {
        RestTemplate overpassRest = new RestTemplate();
        RestTemplate websiteRest = new RestTemplate();
        MockRestServiceServer overpassServer = MockRestServiceServer.createServer(overpassRest);

        String overpassJson = """
                {
                  "elements": [
                    {
                      "type": "node",
                      "id": 1,
                      "lat": 18.5205,
                      "lon": 73.8568,
                      "tags": {
                        "name": "Closest No-Email Clinic",
                        "amenity": "hospital"
                      }
                    },
                    {
                      "type": "node",
                      "id": 2,
                      "lat": 18.5250,
                      "lon": 73.8600,
                      "tags": {
                        "name": "Metro Hospital",
                        "amenity": "hospital",
                        "contact:email": "er@metrohospital.in"
                      }
                    }
                  ]
                }
                """;

        overpassServer.expect(once(), requestTo("https://overpass-api.de/api/interpreter"))
                .andRespond(withSuccess(overpassJson, MediaType.APPLICATION_JSON));

        HospitalService service = new HospitalService(overpassRest, websiteRest);
        HospitalAlertDTO alert = service.findNearestHospital(18.5204, 73.8567);

        assertEquals("Metro Hospital", alert.getHospitalName());
        assertEquals("er@metrohospital.in", alert.getHospitalEmail());
        overpassServer.verify();
    }

    @Test
    void returnsNearestHospitalWithNullEmailWhenNoneHasEmail() throws Exception {
        RestTemplate overpassRest = new RestTemplate();
        RestTemplate websiteRest = new RestTemplate();
        MockRestServiceServer overpassServer = MockRestServiceServer.createServer(overpassRest);

        String overpassJson = """
                {
                  "elements": [
                    {
                      "type": "node",
                      "id": 1,
                      "lat": 18.5205,
                      "lon": 73.8568,
                      "tags": {
                        "name": "Closest Hospital",
                        "amenity": "hospital"
                      }
                    }
                  ]
                }
                """;

        overpassServer.expect(once(), requestTo("https://overpass-api.de/api/interpreter"))
                .andRespond(withSuccess(overpassJson, MediaType.APPLICATION_JSON));

        HospitalService service = new HospitalService(overpassRest, websiteRest);
        HospitalAlertDTO alert = service.findNearestHospital(18.5204, 73.8567);

        assertEquals("Closest Hospital", alert.getHospitalName());
        assertNull(alert.getHospitalEmail());
        overpassServer.verify();
    }

    @Test
    void rejectsInvalidAndAssetEmails() {
        assertFalse(HospitalService.isValidEmail("logo@2x.png"));
        assertFalse(HospitalService.isValidEmail("user@example.com"));
        assertFalse(HospitalService.isValidEmail("error@sentry.io"));
        assertTrue(HospitalService.isValidEmail("casualty@apollo.org"));
    }
}
