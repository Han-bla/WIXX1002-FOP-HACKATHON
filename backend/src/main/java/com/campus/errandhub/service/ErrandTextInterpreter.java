package com.campus.errandhub.service;

import com.campus.errandhub.dto.errand.ErrandPlanRequest;

/**
 * Extension point for natural-language errand input.
 *
 * <p>The core MVP does not need an AI service. A future adapter (for example an
 * OpenAI, Gemini or local-model client) can implement this interface to turn a
 * sentence such as "print my assignment, collect my parcel and buy a notebook
 * before 2 PM" into an {@link ErrandPlanRequest}.</p>
 *
 * <p>The important separation is:</p>
 * <ul>
 *   <li>the AI adapter only extracts text into structured fields;</li>
 *   <li>{@link SmartErrandAssistant} validates every field and performs all
 *       scheduling in Java;</li>
 *   <li>the React frontend only displays the plan response.</li>
 * </ul>
 *
 * <p>If the AI returns an invalid category, priority, time or duration, Java
 * rejects the request with the same validation errors as a hand-written JSON
 * request. The AI is therefore never trusted as the source of business rules.</p>
 */
public interface ErrandTextInterpreter {

    /**
     * Converts natural-language text into the same structured request used by
     * POST /api/errands/plan.
     *
     * @param text             the student's sentence
     * @param startingLocation the campus location the student starts from
     * @param deadline         the overall deadline in yyyy-MM-ddTHH:mm format
     * @param startTime        optional HH:mm start time
     * @return a structured request; Java will validate it before scheduling
     */
    ErrandPlanRequest interpret(String text, String startingLocation,
                                String deadline, String startTime);
}
