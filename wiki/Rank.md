## Rank

The **Rank** provides flexible control over placement sequencing. The rank is an integer, and placements are generally processed in rank order from low to high. The default configuration is that all placements are at the same rank which indicates to openpnp that the placements can be handled in any order, and the [Job Planner](https://github.com/openpnp/openpnp/wiki/Job-Processing#job-planner) makes use of this to calculate an optimised tip loading strategy and an optimised path through all of the placements.

A rank difference 10 or greater indicates a _strict order_. If there is an outstanding placements of rank R then it will block all placements of rank R+10 and greater.

A rank difference less than 10 indicates a _weak preference_: The Job planner will generally load tips for the smallest rank first, and will generally process the placements in the smallest ranks. However the global optimisation strategy is stronger than this preference, and therefore parts are not necessarily placed in rank order when the rank difference is less than 10.

For example the rank feature can be used in a workflow where an expensive IC is only placed on the board after all the low-cost passive parts have already been placed successfully. This can be achieved with the following configuration:

|Rank|Usage|
|----|-----|
|0|All the placements for the passive parts are at rank 0.|
|10|The placement of the expensive ICs are at rank 10. These placements will only be considered after everything else at rank 0 has been successfully placed. |

The absolute value of the rank property does not matter. That configuration using rank 0 and 10 would work the same with ranks 100 and 110.

This more sophisticated example supports a board which has some tall aluminium can capacitors, and lots of other short parts. Some of the shorter parts are located close to the tall can, and it would be impossible to place them after the can without causing a nozzle collision. However there are no specific sequence requirements for all the other parts on the board.

|Rank|Usage|
|----|-----|
|100|The placements which are overshadowed by the tall can are at rank 100. This is a hint to the Job Planner to place them early in the job. |
|105|The majority of placements on the board are at rank 105 because they can be placed at any time. The Job Planner optimiser can choose to place these at the same time as those at rank 100 and at rank 110, because the difference between rank values is less than 10.|
|110|The tall can is at rank 110. This placement will only be considered after the overshadowing parts at rank 100 have been successfully placed. |

The rank feature is new in version 2.5