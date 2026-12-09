"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Mascot } from "@/components/app/Mascot";
import { listCompletedLessons, listLessons, type Lesson } from "@/lib/api";

interface Data {
  lessons: Lesson[];
  done: Set<number>;
  failed: boolean;
}

export default function LearnPage() {
  const [data, setData] = useState<Data | null>(null);
  const [topic, setTopic] = useState("All");

  useEffect(() => {
    let live = true;
    Promise.allSettled([listLessons(), listCompletedLessons()]).then(([lessons, done]) => {
      if (!live) return;
      setData({
        lessons: lessons.status === "fulfilled" ? lessons.value : [],
        done: new Set(done.status === "fulfilled" ? done.value : []),
        failed: lessons.status === "rejected",
      });
    });
    return () => {
      live = false;
    };
  }, []);

  if (!data) return <div className="k-dash" aria-busy="true" />;

  const { lessons, done } = data;
  const finished = lessons.filter((l) => done.has(l.id)).length;
  const percent = lessons.length ? Math.round((finished / lessons.length) * 100) : 0;
  const next = lessons.find((l) => !done.has(l.id));
  const topics = ["All", ...Array.from(new Set(lessons.map((l) => l.category)))];
  const shown = topic === "All" ? lessons : lessons.filter((l) => l.category === topic);

  if (lessons.length === 0) {
    return (
      <div className="k-dash">
        <section className="k-card k-empty">
          <h2>{data.failed ? "We could not load the guides" : "No guides yet"}</h2>
          <p>{data.failed ? "The server isn't answering. Start the back end and refresh." : "New guides will appear here as soon as they are published."}</p>
        </section>
      </div>
    );
  }

  return (
    <div className="k-dash">
      <section aria-label="Learning progress and next guide" className="k-kpis">
        <div className="k-card dark k-progress">
          <div className="k-row k-desk">
            <span className="k-label">Your progress</span>
            <span className="k-chip lime">{percent}%</span>
          </div>
          <div className="k-row">
            <div>
              <h2>Plain-language investing guides</h2>
              <p className="k-label k-gap">
                {finished} of {lessons.length} {lessons.length === 1 ? "guide" : "guides"} finished
                <span className="k-pct"> · {percent}%</span>
              </p>
            </div>
            <div className="k-mascot-box">
              <Mascot variant="smile" />
            </div>
          </div>
          <div className="k-meter" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent} aria-label="Guides finished">
            <div style={{ width: `${percent}%` }} />
          </div>
        </div>

        <div className="k-learn-pills">
          <div className="k-pills" role="group" aria-label="Guide topics">
            {topics.map((t) => (
              <button key={t} type="button" aria-pressed={topic === t} className={topic === t ? "on" : ""} onClick={() => setTopic(t)}>
                {t}
              </button>
            ))}
          </div>
        </div>

        <div className="k-card k-upnext">
          {next ? (
            <>
              <div className="k-row">
                <span className="k-chip dark">Up next</span>
                <span className="k-label">
                  {next.category} / {next.minutes} min read
                </span>
              </div>
              <div>
                <h2 className="k-upnext-title">{next.title}</h2>
                <p className="k-sub body">{next.summary}</p>
              </div>
              <div>
                <Link href={`/learn/${next.id}`} className="k-btn dark">
                  Read guide
                </Link>
              </div>
            </>
          ) : (
            <>
              <span className="k-chip dark">All done</span>
              <div>
                <h2 className="k-upnext-title">You have finished every guide</h2>
                <p className="k-sub body">Open any guide below to read it again. New guides appear here when they are published.</p>
              </div>
            </>
          )}
        </div>
      </section>

      <section aria-label="All guides" className="k-lessons k-desk">
        {lessons.map((l) => {
          const isDone = done.has(l.id);
          return (
            <article key={l.id} className="k-card k-lesson">
              <div className="k-row">
                <span className="k-chip quiet">{l.category}</span>
                {isDone ? <span className="k-chip gain">Done</span> : <span className="k-label">{l.minutes} min read</span>}
              </div>
              <h3 className="k-title">{l.title}</h3>
              <p className="k-sub body">{l.summary}</p>
              <div className="k-row left">
                <Link href={`/learn/${l.id}`} className={isDone ? "k-link" : "k-btn dark small"}>
                  {isDone ? "Read again" : "Start"}
                </Link>
                {isDone && <span className="k-label">{l.minutes} min read</span>}
              </div>
            </article>
          );
        })}
      </section>

      <section aria-label="Guides" className="k-card k-mk-list k-guidelist">
        {shown.map((l) => (
          <Link key={l.id} href={`/learn/${l.id}`} className="k-mk-row">
            <span className="k-grow">
              <strong>{l.title}</strong>
              <small>
                {l.category} · {l.minutes} min read
              </small>
            </span>
            {done.has(l.id) ? <span className="k-chip gain">Done</span> : <span className="k-chev" aria-hidden="true">›</span>}
          </Link>
        ))}
        {shown.length === 0 && <p className="k-mk-empty">No guides in this topic yet.</p>}
      </section>
    </div>
  );
}
