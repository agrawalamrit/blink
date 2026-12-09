
import { useState } from "react";
import { Routes, Route, useNavigate, useParams } from "react-router-dom";
import "./App.css";

const API_BASE = "https://blink-backend-ochre.vercel.app";

function Home()
{
    const navigate = useNavigate();

    const [content, setContent] = useState("");
    const [file, setFile] = useState(null);
    const [mode, setMode] = useState("text");
    const [transferLink, setTransferLink] = useState("");
    const [copied, setCopied] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const [receiveCode, setReceiveCode] = useState("");
    const [receiveError, setReceiveError] = useState("");

    function handleReceive(e)
    {
        e.preventDefault();

        const code = receiveCode.trim().toUpperCase();

        if(!/^[A-HJ-NP-Z2-9]{4}$/.test(code))
        {
            setReceiveError("Enter a valid 4-character transfer code.");
            return;
        }

        setReceiveError("");
        navigate(`/${code}`);
    }

    async function handleSubmit(e)
    {
        e.preventDefault();

        if(mode === "file" && !file)
        {
            setError("Please select a file first.");
            return;
        }

        if(mode === "text" && !content.trim())
        {
            setError("Please enter some content.");
            return;
        }

        setLoading(true);
        setError("");
        setTransferLink("");
        setCopied(false);

        try
        {
            let response;

            if(mode === "file")
            {
                const formData = new FormData();
                formData.append("file", file);

                response = await fetch(`${API_BASE}/api/transfers/file`,
                {
                    method: "POST",
                    body: formData
                });
            }
            else
            {
                response = await fetch(`${API_BASE}/api/transfers`,
                {
                    method: "POST",
                    headers:
                    {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify(
                    {
                        content: content
                    })
                });
            }

            const data = await response.json();

            if(!response.ok)
            {
                throw new Error(data.message || "Transfer creation failed.");
            }

            const link = `${window.location.origin}${data.path}`;

            setTransferLink(link);
        }
        catch(err)
        {
            setError(err.message || "Could not connect to Blink backend.");
        }
        finally
        {
            setLoading(false);
        }
    }

    async function copyLink()
    {
        try
        {
            await navigator.clipboard.writeText(transferLink);
            setCopied(true);
        }
        catch(err)
        {
            setError("Unable to copy link. Please copy it manually.");
        }
    }

    function changeMode(newMode)
    {
        setMode(newMode);
        setTransferLink("");
        setCopied(false);
        setError("");
        setFile(null);
    }

    return (
        <div className="app">
            <nav className="navbar">
                <div className="logo">blink<span>.</span></div>
                <div className="nav-tagline">Transfer. Retrieve. Gone.</div>
            </nav>

            <main className="container">
                <section className="hero">
                    <h1>Move things.<br /><span>Not devices.</span></h1>
                    <p>
                        Transfer files, text and links between any two devices.
                        No accounts. No complications.
                    </p>
                </section>

                <section className="transfer-card">
                    <div className="tabs">
                        <button
                            type="button"
                            className={mode === "text" ? "active" : ""}
                            onClick={() => changeMode("text")}
                        >
                            Text / URL
                        </button>

                        <button
                            type="button"
                            className={mode === "file" ? "active" : ""}
                            onClick={() => changeMode("file")}
                        >
                            File
                        </button>
                    </div>

                    <form onSubmit={handleSubmit}>
                        {mode === "text" ? (
                            <textarea
                                placeholder="Paste your text or URL here..."
                                value={content}
                                onChange={(e) => {
                                    setContent(e.target.value);
                                    setTransferLink("");
                                    setError("");
                                }}
                                required
                            />
                        ) : (
                            <label className="file-upload">
                                <input
                                    type="file"
                                    onChange={(e) => {
                                        setFile(e.target.files[0] || null);
                                        setTransferLink("");
                                        setError("");
                                    }}
                                />
                                <span>Choose a file</span>
                                <small>
                                    {file ? file.name : "Select something to transfer"}
                                </small>
                            </label>
                        )}

                        <button
                            className="submit-btn"
                            type="submit"
                            disabled={loading}
                        >
                            {loading
                                ? mode === "file"
                                    ? "Uploading..."
                                    : "Creating transfer..."
                                : mode === "file"
                                    ? "Upload file →"
                                    : "Generate transfer link →"}
                        </button>
                    </form>

                    {error && (
                        <div className="result">
                            <p>{error}</p>
                        </div>
                    )}

                    {transferLink && (
                        <div className="result">
                            <div className="transfer-code">
                                <p>Your transfer code is</p>
                                <h1>{transferLink.split("/").pop()}</h1>
                                <span>Share this code with the receiving device</span>
                            </div>
                            <p>Your transfer link is ready!</p>

                            <div className="link-box">
                                <span>{transferLink}</span>
                                <button type="button" onClick={copyLink}>
                                    {copied ? "Copied!" : "Copy"}
                                </button>
                            </div>

                            <small>Expires automatically after 2 minutes.</small>
                        </div>
                    )}
                </section>

                <section className="transfer-card receive-home">
                    <h2>Receiving something?</h2>
                    <p>Enter the 4-character code shared with you.</p>

                    <form onSubmit={handleReceive}>
                        <input
                            type="text"
                            placeholder="e.g. K7PX"
                            value={receiveCode}
                            maxLength={4}
                            onChange={(e) => {
                                setReceiveCode(e.target.value.toUpperCase());
                                setReceiveError("");
                            }}
                        />

                        <button className="submit-btn" type="submit">
                            Retrieve transfer →
                        </button>
                    </form>

                    {receiveError && (
                        <div className="result">
                            <p>{receiveError}</p>
                        </div>
                    )}
                </section>

                <section className="features">
                    <div>
                        <span>01</span>
                        <h3>No accounts</h3>
                        <p>Just open the website.</p>
                    </div>

                    <div>
                        <span>02</span>
                        <h3>Any device</h3>
                        <p>Phone, laptop or tablet.</p>
                    </div>

                    <div>
                        <span>03</span>
                        <h3>Gone in 2 min</h3>
                        <p>Temporary by design.</p>
                    </div>
                </section>
            </main>

            <footer>
                blink. © 2026 | Designed & developed by Amrit Agrawal
            </footer>
        </div>
    );
}


function Receive()
{
    const { token } = useParams();
    const navigate = useNavigate();

    const [content, setContent] = useState("");
    const [contentType, setContentType] = useState("");
    const [loading, setLoading] = useState(false);
    const [retrieved, setRetrieved] = useState(false);
    const [error, setError] = useState("");
    const [copied, setCopied] = useState(false);

    async function retrieveContent()
    {
        setLoading(true);
        setError("");
        setContent("");
        setContentType("");
        setRetrieved(false);
        setCopied(false);

        try
        {
            const response = await fetch(
                `${API_BASE}/api/transfers/${encodeURIComponent(token)}`
            );

            const data = await response.json();

            if(!response.ok)
            {
                throw new Error(
                    data.message || "Transfer not found or expired."
                );
            }

            setContentType(data.contentType);

            if(data.contentType === "TEXT")
            {
                setContent(data.content);
            }

            setRetrieved(true);
        }
        catch(err)
        {
            setError(err.message || "Could not retrieve transfer.");
        }
        finally
        {
            setLoading(false);
        }
    }

    async function copyContent()
    {
        try
        {
            await navigator.clipboard.writeText(content);
            setCopied(true);

            setTimeout(() =>
            {
                setCopied(false);
            }, 2000);
        }
        catch(err)
        {
            setError("Could not copy content.");
        }
    }

    return (
        <div className="app">
            <nav className="navbar">
                <div
                    className="logo"
                    onClick={() => navigate("/")}
                    style={{ cursor: "pointer" }}
                >
                    blink<span>.</span>
                </div>

                <div className="nav-tagline">
                    Transfer. Retrieve. Gone.
                </div>
            </nav>

            <main className="container receive-container">
                <section className="transfer-card receive-card">
                    <div className="receive-icon">↓</div>

                    <h1>Your transfer is ready</h1>

                    <p>
                        Someone shared something with you through Blink.
                    </p>

                    <div className="token-box">
                        <small>TRANSFER ID</small>
                        <strong>{token}</strong>
                    </div>

                    <div className="expiry-notice">
                        <span>◷</span>
                        This transfer expires 2 minutes after creation.
                    </div>

                    {!retrieved && (
                        <button
                            className="submit-btn"
                            onClick={retrieveContent}
                            disabled={loading}
                        >
                            {loading ? "Retrieving..." : "Retrieve content →"}
                        </button>
                    )}

                    {error && (
                        <div className="result">
                            <p>{error}</p>
                        </div>
                    )}

                    {retrieved && contentType === "TEXT" && (
                        <div className="result">
                            <p>Your content is here!</p>

                            <div className="link-box">
                                <span style={{ whiteSpace: "pre-wrap" }}>
                                    {content}
                                </span>
                            </div>

                            <button
                                className="submit-btn"
                                onClick={copyContent}
                                style={{ marginTop: "12px" }}
                            >
                                {copied ? "Copied!" : "Copy text"}
                            </button>
                        </div>
                    )}

                    {retrieved && contentType === "FILE" && (
                        <div className="result">
                            <p>Your file is ready!</p>

                            <a
                                className="submit-btn"
                                href={`${API_BASE}/api/transfers/${encodeURIComponent(token)}/download`}
                                style={{
                                    display: "block",
                                    textAlign: "center",
                                    textDecoration: "none"
                                }}
                            >
                                Download file ↓
                            </a>
                        </div>
                    )}

                    <button
                        className="back-btn"
                        onClick={() => navigate("/")}
                    >
                        ← Back to Blink
                    </button>
                </section>
            </main>

            <footer>
                blink. © 2026 | Designed & developed by Amrit Agrawal
            </footer>
        </div>
    );
}


function App()
{
    return (
        <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/:token" element={<Receive />} />
        </Routes>
    );
}

export default App;
