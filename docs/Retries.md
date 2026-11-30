# Retries

Openpnp has several layers of retry loops. The purpose of these retries is to improve the reliability and throughput of the pick and place process. The following breakdown explains how these retry loops interact.

1. The [job planner](https://github.com/openpnp/openpnp/wiki/Job-Processing) selects the placements to handle in this cycle. New in version 2.5: it only selects parts which have an available feeder.

2. It chooses a feeder for this part. Version 2.4 and before: an error is reported if it finds it has selected a part with no feeder enabled.

3. The feeder has multiple attempts to feed. The number of attempts is the "Feed Retry Count" in the feeder configuration. If it continues to fail then the feeder is disabled.

4. The nozzle moves to the pick location and vacuum valve is enabled to pick up the part from the feeder. It moves to safe-Z and performs any vacuum check that has been configured. There can be multiple attempts at this, if picking fails or if the vacuum check shows that there is no part present on the nozzle. Repeat attempts involve the nozzle dipping immediately back down to try picking up the part again. The number of attempts is the "Pick Retry Count" in the feeder configuration.

5. If steps 3 or 4 fail after the designated retries, it can retry the process starting from step 2. The number of retries at this level is "Feed & Pick Retry Count" in the part configuration (Versions before 2.5 this was labelled "Pick Retry Count").

6. Steps 2 through to 5 are repeated for each nozzle.

7. Bottom vision alignment is performed for each nozzle. This can be a [multi-pass](https://github.com/openpnp/openpnp/wiki/Bottom-Vision#multi-pass-vision) process to improve accuracy. Any configured [size checking](https://github.com/openpnp/openpnp/wiki/Bottom-Vision#part-configuration) is performed. If there is an error then the bottom vision alignment process will be retried. The number of attempts is the "Max Vision Attempts" in the job processor

8. Parts are placed, and any rejected parts are discarded.

9. If using the "Alert" [error reporting policy](https://github.com/openpnp/openpnp/wiki/User-Manual#handling-errors), any error in steps 2 through 8 is reported immediately for the operator to correct. If using the "Defer" error reporting policy any error will cause the part to be rejected, the error is recorded in the log and the job continues.

10. In versions 2.4 and previous, the process above is repeated once for each placement.
    
    New in version 2.5, the whole process is repeated and each placement can be processed multiple times. By default, a feeder will be disabled if it has 3 faults in 6 consecutive placements, which consequently stops further retries for its parts. Each placement will be attempted a maximum of 5 times. The configuration for this is in the job processor.