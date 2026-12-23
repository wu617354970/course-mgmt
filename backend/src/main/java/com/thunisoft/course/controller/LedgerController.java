package com.thunisoft.course.controller;

import com.thunisoft.course.common.PageResult;
import com.thunisoft.course.dto.LedgerView;
import com.thunisoft.course.dto.UpdateLedgerReq;
import com.thunisoft.course.dto.UpdatePaidAtReq;
import com.thunisoft.course.entity.HourLedger;
import com.thunisoft.course.security.RequireRole;
import com.thunisoft.course.security.UserContext;
import com.thunisoft.course.service.LedgerCorrectionService;
import com.thunisoft.course.service.LedgerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/hour-ledgers")
public class LedgerController {

    @Autowired
    private LedgerService ledgerService;
    @Autowired
    private LedgerCorrectionService ledgerCorrectionService;

    @GetMapping
    public PageResult<LedgerView> list(@RequestParam(required = false) Long studentId,
                                       @RequestParam(required = false) Long courseTypeId,
                                       @RequestParam(required = false) String type,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                       @RequestParam(defaultValue = "0") int offset,
                                       @RequestParam(defaultValue = "20") int limit) {
        return ledgerService.list(UserContext.require(), studentId, courseTypeId, type, from, to, offset, Math.min(limit, 200));
    }

    @PatchMapping("/{id}/paid-at")
    @RequireRole({"ADMIN"})
    public HourLedger updatePaidAt(@PathVariable Long id, @Valid @RequestBody UpdatePaidAtReq req) {
        return ledgerService.updatePaidAt(id, req.getPaidAt());
    }

    @PatchMapping("/{id}")
    @RequireRole({"ADMIN"})
    public HourLedger update(@PathVariable Long id, @Valid @RequestBody UpdateLedgerReq req) {
        return ledgerCorrectionService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @RequireRole({"ADMIN"})
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ledgerCorrectionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
