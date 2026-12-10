package com.inspection;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class InspectionResourceTest {

    @Test
    void rejectsEngineWithoutKeyAndMajorDamageWithoutPhoto() {
        given().contentType(ContentType.JSON)
                .body("""
                        {"vehicle_id":1,"inspector_name":"Rina","has_key":false,
                         "items":[{"point_code":"ENG_STARTUP","condition":"GOOD","note":null,"photo_refs":[]}]}
                        """)
                .when().post("/api/v1/inspections")
                .then().statusCode(400)
                .body("errors.field", hasItem("items.ENG_STARTUP"));

        given().contentType(ContentType.JSON)
                .body("""
                        {"vehicle_id":1,"inspector_name":"Rina","has_key":true,
                         "items":[{"point_code":"EXT_FRONT","condition":"MAJOR_DAMAGE","note":"Rusak","photo_refs":[]}]}
                        """)
                .when().post("/api/v1/inspections")
                .then().statusCode(400)
                .body("errors.field", hasItem("items.EXT_FRONT"));
    }

    @Test
    void rejectsIllegalTransitionAndStaleVersion() {
        long id = createDraft("Transition test");

        given().contentType(ContentType.JSON)
                .body("{\"to\":\"APPROVED\",\"actor\":\"Supervisor\"}")
                .when().post("/api/v1/inspections/{id}/transition", id)
                .then().statusCode(409)
                .body("errors.field", hasItem("to"));

        given().contentType(ContentType.JSON)
                .body("{\"version\":1,\"inspector_name\":\"Updated\",\"has_key\":true,\"items\":[]}")
                .when().put("/api/v1/inspections/{id}", id)
                .then().statusCode(200)
                .body("data.version", equalTo(2));

        given().contentType(ContentType.JSON)
                .body("{\"version\":1,\"inspector_name\":\"Stale\",\"has_key\":true,\"items\":[]}")
                .when().put("/api/v1/inspections/{id}", id)
                .then().statusCode(409)
                .body("errors.field", hasItem("version"));
    }

    @Test
    void returnsDuplicateWithoutCreatingSecondAudit() {
        String clientId = UUID.randomUUID().toString();
        String payload = syncPayload(clientId, null, "Duplicate test");

        long inspectionId = longValue(given().contentType(ContentType.JSON).body(payload)
                .when().post("/api/v1/inspections/sync")
                .then().statusCode(200)
                .body("data.results[0].result", equalTo("CREATED"))
                .extract().path("data.results[0].inspection_id"));

        given().contentType(ContentType.JSON).body(payload)
                .when().post("/api/v1/inspections/sync")
                .then().statusCode(200)
                .body("data.results[0].result", equalTo("DUPLICATE"));

        given().when().get("/api/v1/inspections/{id}/audit", inspectionId)
                .then().statusCode(200)
                .body("data", hasSize(1))
                .body("data[0].action", equalTo("CREATED"));
    }

    @Test
    void returnsConflictForStaleSyncWithoutChangingData() {
        String clientId = UUID.randomUUID().toString();
        long inspectionId = longValue(given().contentType(ContentType.JSON).body(syncPayload(clientId, null, "Before update"))
                .when().post("/api/v1/inspections/sync")
                .then().statusCode(200)
                .body("data.results[0].result", equalTo("CREATED"))
                .extract().path("data.results[0].inspection_id"));

        given().contentType(ContentType.JSON).body(syncPayload(clientId, 1, "After update"))
                .when().post("/api/v1/inspections/sync")
                .then().statusCode(200)
                .body("data.results[0].result", equalTo("UPDATED"))
                .body("data.results[0].server_version", equalTo(2));

        given().contentType(ContentType.JSON).body(syncPayload(clientId, 1, "Stale change"))
                .when().post("/api/v1/inspections/sync")
                .then().statusCode(200)
                .body("data.results[0].result", equalTo("CONFLICT"))
                .body("data.results[0].server_version", equalTo(2))
                .body("data.results[0].server_status", equalTo("DRAFT"));

        given().when().get("/api/v1/inspections/{id}", inspectionId)
                .then().statusCode(200)
                .body("data.inspector_name", equalTo("After update"))
                .body("data.version", equalTo(2));
    }

    private long createDraft(String inspectorName) {
        return longValue(given().contentType(ContentType.JSON)
                .body("{\"vehicle_id\":1,\"inspector_name\":\"%s\",\"has_key\":true,\"items\":[]}".formatted(inspectorName))
                .when().post("/api/v1/inspections")
                .then().statusCode(201)
                .body("data.id", notNullValue())
                .extract().path("data.id"));
    }

    private String syncPayload(String clientId, Integer baseVersion, String inspectorName) {
        String base = baseVersion == null ? "null" : baseVersion.toString();
        return """
                {"device_id":"test-device","inspections":[
                  {"client_id":"%s","base_version":%s,"vehicle_id":1,
                   "inspector_name":"%s","has_key":true,"status":"DRAFT","items":[]}
                ]}
                """.formatted(clientId, base, inspectorName);
    }

    private long longValue(Object value) {
        return ((Number) value).longValue();
    }
}
