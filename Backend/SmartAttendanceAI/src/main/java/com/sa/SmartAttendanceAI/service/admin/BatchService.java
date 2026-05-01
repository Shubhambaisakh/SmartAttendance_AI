package com.sa.SmartAttendanceAI.service.admin;

import com.sa.SmartAttendanceAI.dto.CreateBatchRequest;
import com.sa.SmartAttendanceAI.entity.Attendance;
import com.sa.SmartAttendanceAI.entity.AttendanceSession;
import com.sa.SmartAttendanceAI.entity.Batches;
import com.sa.SmartAttendanceAI.entity.Student;
import com.sa.SmartAttendanceAI.entity.Timetable;
import com.sa.SmartAttendanceAI.repository.AttendanceRepository;
import com.sa.SmartAttendanceAI.repository.AttendanceSessionRepository;
import com.sa.SmartAttendanceAI.repository.BatchRepository;
import com.sa.SmartAttendanceAI.repository.RegistrationTokenRepository;
import com.sa.SmartAttendanceAI.repository.StudentRepository;
import com.sa.SmartAttendanceAI.repository.TimetableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BatchService {

    private final BatchRepository batchRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceSessionRepository attendanceSessionRepository;
    private final RegistrationTokenRepository registrationTokenRepository;
    private final StudentRepository studentRepository;
    private final TimetableRepository timetableRepository;

    public BatchService(BatchRepository batchRepository,
                        AttendanceRepository attendanceRepository,
                        AttendanceSessionRepository attendanceSessionRepository,
                        RegistrationTokenRepository registrationTokenRepository,
                        StudentRepository studentRepository,
                        TimetableRepository timetableRepository) {
        this.batchRepository = batchRepository;
        this.attendanceRepository = attendanceRepository;
        this.attendanceSessionRepository = attendanceSessionRepository;
        this.registrationTokenRepository = registrationTokenRepository;
        this.studentRepository = studentRepository;
        this.timetableRepository = timetableRepository;
    }

    public Batches createBatch(CreateBatchRequest request) {

        String generatedName =
                request.getDepartment() + "-" +
                request.getYear() + "-" +
                request.getSection();

        if(batchRepository.existsByName(generatedName)) {
            throw new RuntimeException("Batch already exists");
        }

        Batches batch = new Batches();
        batch.setName(generatedName);
        batch.setDepartment(request.getDepartment());
        batch.setYear(request.getYear());
        batch.setSection(request.getSection());

        return batchRepository.save(batch);
    }

    public List<Batches> getAllBatches() {
        return batchRepository.findAll();
    }

    @Transactional
    public void deleteBatch(Long id) {
        Batches batch = batchRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Batch not found"));

        List<Student> students = studentRepository.findByBatchId(id);
        for (Student student : students) {
            List<Attendance> studentAttendances =
                    attendanceRepository.findByStudentIdOrderByAttendanceDateDesc(student.getId());
            if (!studentAttendances.isEmpty()) {
                attendanceRepository.deleteAll(studentAttendances);
            }

            if (student.getEmail() != null && !student.getEmail().isBlank()) {
                registrationTokenRepository.deleteByEmail(student.getEmail());
            }
        }

        List<Timetable> timetables = timetableRepository.findByBatchId(id);
        for (Timetable timetable : timetables) {
            List<Attendance> timetableAttendances = attendanceRepository.findByTimetableId(timetable.getId());
            if (!timetableAttendances.isEmpty()) {
                attendanceRepository.deleteAll(timetableAttendances);
            }

            List<AttendanceSession> sessions =
                    attendanceSessionRepository.findByTimetableId(timetable.getId());
            if (!sessions.isEmpty()) {
                attendanceSessionRepository.deleteAll(sessions);
            }
        }

        if (!students.isEmpty()) {
            studentRepository.deleteAll(students);
        }

        if (!timetables.isEmpty()) {
            timetableRepository.deleteAll(timetables);
        }

        batchRepository.deleteById(id);
    }
}
