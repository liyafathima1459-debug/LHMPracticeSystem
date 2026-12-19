# LHM Practice System – UC-01 Start Treatment Course

Applied Software Engineering (CP6UA19O) – Assignment 2
Liya Fathima Kooliyattayil – 33151136 – University of West London

Java implementation of use case UC-01 Start Treatment Course for the
LH Medical Company case study, with OCL business rules (BR01–BR15)
enforced in code and 43 JUnit tests.

## Requirements
- Apache NetBeans 31 (Java with Ant project)
- JDK 26
- JUnit 4.13.2 and Hamcrest 1.3 (test libraries)

## How to run
1. Open the project in NetBeans (File → Open Project).
2. Add the test libraries: right-click the project → Properties →
   Libraries → Compile Tests → + (Classpath) → Add Library →
   JUnit 4.13.2, then Hamcrest 1.3 → OK.
3. Demo: right-click `src/lhm/app/Main.java` → Run File.
4. OCL demo: right-click `src/lhm/app/OclDemo.java` → Run File.
5. Tests: right-click the project → Test (Alt+F6). Expected: 43 tests passed.

## Packages
| Package | Contents |
| --- | --- |
| lhm.app | Main, OclDemo, SeedData |
| lhm.appointment | Appointment, OnlineAppointment, WalkInAppointment |
| lhm.course | TreatmentCourse, Service and subclasses, CostAdjustment and subclasses |
| lhm.model | Person hierarchy, MedicalHistory, InsurancePolicy, enums |
| lhm.notification | Bridge pattern: Notification + NotificationGateway |
| lhm.ocl | Ocl helper and ConstraintViolationException |
| lhm.system | LHMPracticeSystem facade |
| test/lhm | 4 JUnit test classes (43 tests) |
