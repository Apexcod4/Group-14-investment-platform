-- Which lessons each member has finished, so the learning hub can show progress.
create table lesson_progress (
    user_id      bigint    not null references users (id),
    lesson_id    bigint    not null references lessons (id),
    completed_at timestamp not null,
    primary key (user_id, lesson_id)
);
