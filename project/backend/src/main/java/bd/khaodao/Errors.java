package bd.khaodao;

import java.util.Map;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class Errors {
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> expected(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",Objects.requireNonNullElse(e.getReason(),"Request failed"))); }
    @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> conflict() { return ResponseEntity.status(409).body(Map.of("message","This record already exists or conflicts with another change.")); }
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class) ResponseEntity<?> malformed() { return ResponseEntity.badRequest().body(Map.of("message","Invalid JSON request.")); }
    @ExceptionHandler(Exception.class) ResponseEntity<?> unexpected(Exception e) { org.slf4j.LoggerFactory.getLogger(Errors.class).error("Request failed",e); return ResponseEntity.internalServerError().body(Map.of("message","Server error. Please try again.")); }
}
