## This is a loose collection of ToDo's and NiceToHave's that should be added to enhance OpenPnP.

### From [https://groups.google.com/d/msgid/openpnp/ab587074-a9e6-4811-ae1b-58bccd7bc040%40makr.zone](https://groups.google.com/d/msgid/openpnp/ab587074-a9e6-4811-ae1b-58bccd7bc040%40makr.zone) is a list of enhancements to make the setup and installation process more user-friendly and less support-heavy:

The first step would be to classify the problems as they occur. If I were to try that from my memory then it would be as follows:

* **Bad guidance out there.** Lots of Youtubers etc. still showing old, bad and even plainly wrong ways to setup the machine. Most of them not using Issues&Solutions, or unhappily straying from it.
Remedy: make a autoritative setup video from scratch with a bunch of machines that have all the common features, like both belt and cam dual nozzles, and a contact probing single nozzle (Liteplacer). These should be straight-forward DIY machines, not some impossible to achieve and expensive super precision modded Übermachines. Such a video should be doable via community effort, some "director" asking machine owners to backup and reset their machine config and shoot certain I&S footage, then edit it all together.

* **Bad configs (machine.xml) being distributed:** the Lumen's is the most detrimental.
    Remedy: make and advertise version 3 of OpenPnP so users feel compelled to upgrade. Then in that version, detect the bad apples and warn users. Attached is a proposal that I made to the Lumen guys to setup any well-know machine, but still go through Issues&Solutions properly. This is not limited to Lumen, it could be adopted by any manufacturer endorsing OpenPnP.
    Bad stuff to buy, like the detrimental "military" calibration PCB.
    Remedy: try (again!) to talk to the guys. Also a topic in the attachment.
    RTFM- and "I know it better"-Problems: those will forever haunt us.
    Remedy: none. But be aware that they exist, and don't beat yourself up too much over them.

* **Starting into vision calibration, without having Machine motion setup right (which obviously then also poisons vision calibration):** it is no longer sufficient to tell users that they should check that the machine "moves right" using Pronterface et al, before even starting with OpenPnP. Issues&Solutions now proposes the G-code automatically, which means that users effectively don't need to know G-code any more (and that's okay).
    Remedy: add solutions that tell the user to lay a ruler on the machine table in certain ways and check if machine moves the right distance, and in the intended right-handed Cartesian Coordinate sense. No vision yet, I'm talking about instructions to the user, and asking them to confirm what should happen on the machine. Maybe some trick questions too, so nobody applies their "I know it better" backward engineering to the answers (it happens). This solutions come after G-code setup, but before vision setup. Dito for rotation and Z.

* **Starting into vision, without the camera light properly set up:** users keep thinking they can make it work with ambient light or some "tacked-on" bad preliminary light that they intend to fix later.
    Remedy:  as one of the first steps in vision calibration, add a brightness change measurement in order to check if the light actuators work (but allow machines with light always "on", i.e. no light actuators assigned). With the light on, add I&S  instructions to hold a gray card (find some "life hack" version of a gray card) in front and check evenness or at least circular symmetry of lighting. Check for noise level, and frame rate (see [here](https://makr.zone/camera-fps-cpu-load-and-lighting-exposure/519/) how frame rate relates to lighting). Reject insufficient specs. Disallow I&S progress.

* **No shade behind nozzle:** users keep thinking they can get away with no or insufficient shades set up.
    Remedy: make the background calibration mandatory. Fail if not good enough (Note, currently it just reports a bad case but does not block nozzle calibration).

* **No Issue&Solutions for vacuum setup:** there is currently no Issues&Solutions support to setup vacuum valves, pump and (optional) sensing. Subsequently, precision nozzle to camera offset calibration might fail. Needless to say you also can't properly pick and place.
    Remedy: add new solutions, which I agree is quite hard to do. Propose some setup steps. Check that actuators work. Use some test parts, propose dwell timing, etc. But make sure these are very simple tests performed "ad-hoc" on the calibration rig, with parts manually put there, no feeders must be assumed to be present yet.

* **"Blame the messenger" problem:** as @Tony rightly said several times, if camera calibrations (both preliminary and advanced) fail, we are nowadays 95% sure this is a diagnosis of a underlying problem, rather than a failure of the calibration method itself.
    Remedy: many cases will no longer occur, when the above points are remedied. Then remodel and instrument the calibration methods to detect unacceptable results, like inconsistent / impossible fiducial detections, too much tilt or distortion. If this happens, point to underlying problems in unmistakable terms. Try to help the user with instructions. Do not apply the calibration. Disallow I&S progress.

### From [https://groups.google.com/d/msgid/openpnp/47246f36-80ab-41ec-813e-4a73d653dca7%40makr.zone](https://groups.google.com/d/msgid/openpnp/47246f36-80ab-41ec-813e-4a73d653dca7%40makr.zone) on feedcount and remaining parts per feeder:

AFAIK, only a few feeders have feed counts yet. Refactoring this to be a base class feature would be nice, an incrementFeedCount() call would have to be added for feeders that don't yet (careful to not double it). And then we could also add a start Quantity in the base class. 

Ideally, this would move all the (existing) base class stuff to a new tab/separate wizard.

And there on the GUI, we could also display the difference, i.e., estimated Remaining parts (no need to save it, it can be calculated on the fly).

Maybe it would also make sense to add a Remaining column to the Parts table, for quick inventory.

### From [https://groups.google.com/d/msgid/openpnp/40444747-5236-476c-8a31-ad06d1a595a6%40makr.zone](https://groups.google.com/d/msgid/openpnp/40444747-5236-476c-8a31-ad06d1a595a6%40makr.zone):

The nozzle class should be refactored to support autofocus part height sending with bottom camera configured for a specific Z. At present the default is to configure the camera Z using autofocus. For autofocus part height sensing the camera Z is then the reference. If the camera is configured for a different Z, the autofocus part height sensing needs a new/separate reference Z.

### The simple.xml parser framework shall be replaced

As discussed a few times (e.g. [https://groups.google.com/d/msgid/openpnp/acef4664dea22ec6113dafa721bd0263%40hedhman.org](https://groups.google.com/d/msgid/openpnp/acef4664dea22ec6113dafa721bd0263%40hedhman.org)) the simple.xml framework that's currently used to load/store config files, lacks the ability to ignore excessive tags/attributes which makes it impossible to remove deprecated.