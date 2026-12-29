package com.example.ngac.experiments;

import com.example.ngac.PolicyMachine;
import com.example.ngac.method.*;
import org.junit.jupiter.api.Test;

import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** On every policy: same decisions as the Policy Machine, same anomalies as the definitions. */
class PoliciesTest {
    @Test
    void decisionsAndAnomalies() throws Exception {
        try (var files = Files.list(Path.of("policies"))) {
            for (Path f : files.toList()) {
                var row = new Experiments.Row();
                row.add(PolicyMachine.load(f));
                for (String k : new String[]{"differences", "differences_without_exclusion", "false_positives", "false_negatives", "removals_changing_a_decision"})
                    assertEquals(0, row.values.get(k), f + ": " + k);
            }
        }
    }

    @Test
    void runningExampleOfThePaper() throws Exception {
        FlattenedGraph g = Flattening.flatten(Experiments.load("RunningExample"));
        assertEquals(5, g.fp.size());
        assertEquals(6, RedundancyDetection.detect(g).size());
        assertEquals(7, ConflictDetection.detect(g).size());
    }
}
