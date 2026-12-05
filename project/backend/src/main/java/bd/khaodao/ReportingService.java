package bd.khaodao;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import static bd.khaodao.RescueSupport.role;
import static bd.khaodao.RescueSupport.user;

@Service
class ReportingService {
    private final ReportingRepository reports;
    private final JdbcTemplate db;

    ReportingService(ReportingRepository reports, JdbcTemplate db) {
        this.reports = reports;
        this.db = db;
    }

    Map<String, Object> report(String actor) {
        role(user(db, actor), "ADMIN");
        var result = reports.counts();
        result.put("allocated", reports.allocated());
        result.put("totalQty", reports.totalQuantity());
        result.put("remainingQty", reports.remainingQuantity(System.currentTimeMillis()));
        return result;
    }
}
