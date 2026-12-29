# NADA: NGAC Anomaly Detection Analyzer

NADA finds the redundancies and the conflicts of an NGAC policy. It is built on the core library of the
NIST Policy Machine (`policy-machine-core` 4.0.1-rc.1), which is not modified.

1. The policy file is loaded into the Policy Machine, then read back from it.
2. **Flattening**: each prohibition becomes one or several edges of the authorization graph (graph `G_F`).
3. **Detection**: the redundancies and the conflicts are found on `G_F`, each with its pattern (1 to 19).

## Start NADA

1. Install Java 21 or newer (<https://adoptium.net>) and Maven (<https://maven.apache.org>).
2. Download NADA and unzip it.
3. On Windows, double-click `run.bat`. On macOS or Linux, open a terminal in the folder and type `sh run.sh`.

The first start downloads the libraries and needs an Internet connection.

## Use NADA

1. Select a policy on the left, or click **Open policy...**.
2. Click **1. Flatten prohibitions**: the dotted edges are the flattened prohibitions.
3. Click **2. Detect anomalies**, then select an anomaly: its two rules are highlighted in the graph.

## Policies

| File in `policies` | Content |
|---|---|
| `LawFirm`, `Medical_v1` to `Medical_v8` | policies published with [POMA](https://github.com/dianxiangxu/POMA); one user per user attribute was added to the medical policies |
| `Patterns` | one instance of each of the 19 patterns, and 19 near misses |
| `RunningExample` | running example of the paper |

To analyze your own policy, write a file like `policies/RunningExample.json`:

- `nodes`: name and type (`PC`, `UA`, `OA`, `U`, `O`);
- `assignments`: the `source` is assigned to the `target`;
- `associations`: user attribute (`source`), access rights (`operations`), attribute (`target`), and optionally a `name`;
- `prohibitions`: `subject`, access rights (`ops`), `containers` (`false` = inclusion attribute, `true` = exclusion
  attribute), and `intersection` (`true` = conjunctive, `false` = disjunctive).

## Experiments of the paper

On Windows, double-click `experiments.bat`. On macOS or Linux, type `sh experiments.sh`.

| File in `results` | Content |
|---|---|
| `policies.csv` | metrics of the policies |
| `decisions_and_anomalies.csv` | RQ1 (decisions) and RQ2 (anomalies) |
| `scalability.csv` | RQ3 (time) |

`mvn test` checks the decisions and the anomalies on all the policies.

## Code

| In `src/main/java/com/example/ngac` | Role |
|---|---|
| `PolicyMachine` | the only link with the NIST Policy Machine: load, read, decisions |
| `method` | flattening, Redundancy Detection, Conflict Detection |
| `gui` | the window |
| `experiments` | the experiments of the paper |
