package bd.khaodao;

import java.util.Map;
import org.springframework.stereotype.Service;

@Service
class ReportingService {
    private final ReportingRepository reports;

    ReportingService(ReportingRepository reports) {
        this.reports = reports;
    }

    Map<String, Object> report() {
        return reports.counts();
    }
}
