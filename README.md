# SteriTrack Pro



**QR-Based Sterile Instrument Traceability and Release Control**



SteriTrack Pro is a Java Spring Boot web application prototype designed to demonstrate QR-based tracking of surgical instruments through a structured reprocessing workflow.



## Features



- Employee and Checker authentication with role-based access.

- QR identification for instruments and trays.

- QR camera scanning and manual lookup.

- Four sequential workflow stages:

&#x20; 1. Sterilization

&#x20; 2. Verification

&#x20; 3. Cooling

&#x20; 4. Sterile Storage

- Instrument processing history with operator and timestamp details.

- Urgent priority marking.

- Checker dashboard for reviewing processing records.

- Accept, reject, and hold release decisions.

- Server-side release checks.

- Responsive web interface with light and dark appearance modes.



## Technology Stack



- Java 21

- Spring Boot

- Spring Security

- Maven

- Spring Data JPA

- H2 database

- HTML, CSS and JavaScript



## Requirements



- Java 21

- Maven 3.9 or later

- Modern web browser



## Run Locally



Clone the repository:



```bash

git clone https://github.com/k-ashwin21/SteriTrack-Pro.git

cd SteriTrack-Pro

```



Start the application:



```bash

mvn spring-boot:run

```



Open:



http://localhost:8080



The default local database is stored in `./data/steriletrace`.



## Configuration



The application supports local H2 configuration and includes an example MySQL profile.



Configure database credentials using secure environment variables before any hosted deployment. Never commit passwords, database files, or private environment configuration to GitHub.



Checker and administrator accounts can be initialized using environment variables. Do not assume default demonstration credentials are available.



## Security



The application includes Spring Security authentication, role-based access restrictions, password hashing, session handling and CSRF protection.



Additional production hardening, security testing and infrastructure configuration are required before public or institutional use.



## Project Limitations



SteriTrack Pro is a prototype traceability and workflow-control application.



It does not independently establish sterility, validate sterilization cycles, or directly communicate with sterilizer equipment.



It is not a clinically validated sterilization system and must not be used to make real-world clinical release decisions.



## Future Improvements



- Automated testing and security hardening.

- Managed production database.

- Improved audit logging.

- Multi-factor authentication.

- Equipment integration.

- Reporting and analytics.

- Deployment monitoring.



## License



To be determined.

