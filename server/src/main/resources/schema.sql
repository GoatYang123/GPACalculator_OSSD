-- 每名学生按课程独立保存；学生身份仅以带服务端密钥的哈希存储。
CREATE TABLE IF NOT EXISTS gpa_courses (
    student_hash VARCHAR(64) NOT NULL,
    subject_key VARCHAR(160) NOT NULL,
    subject_name VARCHAR(80) NOT NULL,
    target DECIMAL(5,2) NOT NULL CHECK (target BETWEEN 0 AND 100),
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (student_hash, subject_key)
);

CREATE TABLE IF NOT EXISTS gpa_assessments (
    student_hash VARCHAR(64) NOT NULL,
    subject_key VARCHAR(160) NOT NULL,
    item_order INTEGER NOT NULL,
    assessment_name VARCHAR(80) NOT NULL,
    category VARCHAR(20) NOT NULL,
    weight_percent DECIMAL(5,2) NOT NULL CHECK (weight_percent > 0 AND weight_percent <= 100),
    score_percent DECIMAL(5,2) NULL CHECK (score_percent BETWEEN 0 AND 100),
    PRIMARY KEY (student_hash, subject_key, item_order),
    CONSTRAINT fk_gpa_assessment_course FOREIGN KEY (student_hash, subject_key)
        REFERENCES gpa_courses(student_hash, subject_key) ON DELETE CASCADE
);
