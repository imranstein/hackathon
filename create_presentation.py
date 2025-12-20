
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.enum.text import PP_ALIGN
from pptx.dml.color import RGBColor
import os

def create_presentation():
    prs = Presentation()
    
    # helper for slide creation
    def add_slide(layout_index, title_text, content_text=None):
        slide_layout = prs.slide_layouts[layout_index]
        slide = prs.slides.add_slide(slide_layout)
        
        # Set Title
        if slide.shapes.title:
            slide.shapes.title.text = title_text
            
        # Set Content
        if content_text and len(slide.placeholders) > 1:
            slide.placeholders[1].text = content_text
            
        return slide

    # Images
    # Images
    bg_image = "/Users/imranabdul/.gemini/antigravity/brain/2b42a311-c53d-4aa8-a75f-acb4be24c5a6/presentation_background_1766146756914.png"
    arch_image = "/Users/imranabdul/.gemini/antigravity/brain/2b42a311-c53d-4aa8-a75f-acb4be24c5a6/architecture_diagram_1766146777559.png"

    # --- Slide 1: Title ---
    # Use blank layout for custom title slide
    slide = prs.slides.add_slide(prs.slide_layouts[6]) 
    
    # Background Image
    if os.path.exists(bg_image):
        slide.shapes.add_picture(bg_image, 0, 0, width=prs.slide_width, height=prs.slide_height)

    # Title Text (White overlay)
    left = Inches(1)
    top = Inches(2.5)
    width = Inches(8)
    height = Inches(2)
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    tf.text = "Credit Tier AI Platform"
    
    p = tf.paragraphs[0]
    p.font.bold = True
    p.font.size = Pt(60)
    p.font.color.rgb = RGBColor(255, 255, 255)
    p.alignment = PP_ALIGN.CENTER

    # Subtitle
    top = Inches(4.5)
    txBox2 = slide.shapes.add_textbox(left, top, width, height)
    tf2 = txBox2.text_frame
    tf2.text = "AI-Powered Credit Decisioning for Financial Inclusion"
    p2 = tf2.paragraphs[0]
    p2.font.size = Pt(32)
    p2.font.color.rgb = RGBColor(200, 200, 200)
    p2.alignment = PP_ALIGN.CENTER

    # --- Slide 2: The Problem ---
    slide = add_slide(1, "The Problem: Financial Exclusion")
    tf = slide.placeholders[1].text_frame
    tf.text = "Financial inclusion remains Africa's biggest challenge."
    p = tf.add_paragraph()
    p.text = "• 70% of Africans are unbanked or underbanked."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "• Traditional credit scoring fails for informal economy workers."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "• Banks reject applications due to lack of formal credit history."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "• Manual underwriting is slow, expensive, and inconsistent."
    p.level = 1

    # --- Slide 3: Our Solution ---
    slide = add_slide(1, "Our Solution: Credit Tier AI")
    tf = slide.placeholders[1].text_frame
    tf.text = "An intelligent decisioning platform using alternative data and AI."
    p = tf.add_paragraph()
    p.text = "How It Works:"
    p.level = 0
    p = tf.add_paragraph()
    p.text = "1. Customer Data (Wallet, Mobile Money)"
    p.level = 1
    p = tf.add_paragraph()
    p.text = "2. AI Analysis (Transaction Patterns)"
    p.level = 1
    p = tf.add_paragraph()
    p.text = "3. Risk Score & Tier Assignment (1-5)"
    p.level = 1
    p = tf.add_paragraph()
    p.text = "4. Instant Credit Decision (Approve/Review/Reject)"
    p.level = 1

    # --- Slide 4: Key Features ---
    slide = add_slide(1, "Key Features")
    tf = slide.placeholders[1].text_frame
    tf.text = "Designed for Trust and Speed"
    p = tf.add_paragraph()
    p.text = "🤖 AI-Powered Scoring: Analyzes wallet age, patterns, and behavior."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "🛡️ Ethical Guardrails: No bias on gender, religion, or ethnicity."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "📊 Explainable Decisions: RAG-based explanations for every outcome."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "⚡ Real-Time Processing: Decisions in under 3 seconds."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "🔄 Agent Workflow: Human-in-the-loop review for edge cases."
    p.level = 1

    # --- Slide 5: Technical Architecture ---
    slide = add_slide(5, "Technical Architecture") # Title Only layout usually
    
    # Add Architecture Image
    if os.path.exists(arch_image):
        left = Inches(1.5)
        top = Inches(2)
        height = Inches(4.5)
        slide.shapes.add_picture(arch_image, left, top, height=height)
    else:
        # Fallback text if image missing
        txBox = slide.shapes.add_textbox(Inches(1), Inches(2), Inches(8), Inches(4))
        tf = txBox.text_frame
        tf.text = "Dashboard (React) -> Decisioning API (Spring Boot) -> PostgreSQL\n       |\n       v\nModel Service & AI Service (FastAPI)"

    # --- Slide 6: Credit Tier System ---
    slide = add_slide(1, "The Credit Tier System")
    tf = slide.placeholders[1].text_frame
    
    # Create a table
    rows = 6
    cols = 4
    left = Inches(0.5)
    top = Inches(2.0)
    width = Inches(9.0)
    height = Inches(0.8)
    
    table = slide.shapes.add_table(rows, cols, left, top, width, height).table
    
    # Headers
    headers = ["Tier", "Risk Score", "Decision", "Credit Limit"]
    for i, h in enumerate(headers):
        table.cell(0, i).text = h
        
    data = [
        ["Tier 1", "85-100%", "✅ Approve", "Up to 50,000 ETB"],
        ["Tier 2", "70-84%", "✅ Approve", "Up to 25,000 ETB"],
        ["Tier 3", "55-69%", "🔄 Review", "Up to 12,000 ETB"],
        ["Tier 4", "40-54%", "🔄 Review", "Up to 5,000 ETB"],
        ["Tier 5", "0-39%", "❌ Reject", "0 ETB"]
    ]
    
    for row_idx, row_data in enumerate(data):
        for col_idx, cell_data in enumerate(row_data):
            table.cell(row_idx+1, col_idx).text = cell_data

    # --- Slide 7: Trust & Safety ---
    slide = add_slide(1, "Trust & Safety: Ethical AI")
    tf = slide.placeholders[1].text_frame
    
    p = tf.add_paragraph()
    p.text = "Explicit Prohibited Features (Guardrails):"
    p.font.bold = True
    
    p = tf.add_paragraph()
    p.text = "❌ Gender  ❌ Religion  ❌ Ethnicity  ❌ Political Affiliation"
    p.level = 1
    
    p = tf.add_paragraph()
    p.text = ""
    
    p = tf.add_paragraph()
    p.text = "Explainability:"
    p.font.bold = True
    
    p = tf.add_paragraph()
    p.text = "• Every decision includes policy rule mappings."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "• Human-readable explanations generated by RAG."
    p.level = 1
    p = tf.add_paragraph()
    p.text = "• Similar historical cases for context."
    p.level = 1

    # --- Slide 8: Business Model ---
    slide = add_slide(1, "Business Model")
    tf = slide.placeholders[1].text_frame
    
    p = tf.add_paragraph()
    p.text = "1. API Usage"
    p.font.bold = True
    p = tf.add_paragraph()
    p.text = "Pay-per-decision pricing for massive scale."
    p.level = 1
    
    p = tf.add_paragraph()
    p.text = "2. SaaS Platform"
    p.font.bold = True
    p = tf.add_paragraph()
    p.text = "Monthly subscription for dashboard access."
    p.level = 1
    
    p = tf.add_paragraph()
    p.text = "3. Enterprise Deployments"
    p.font.bold = True
    p = tf.add_paragraph()
    p.text = "Custom integration & model training for large banks."
    p.level = 1

    # --- Slide 9: Tech Stack ---
    slide = add_slide(1, "Technology Stack")
    tf = slide.placeholders[1].text_frame
    p = tf.add_paragraph()
    p.text = "• Frontend: React 19 + Vite 7 (Modern Dashboard)"
    p = tf.add_paragraph()
    p.text = "• Backend API: Spring Boot 3.2 (Robust Java API)"
    p = tf.add_paragraph()
    p.text = "• ML & AI: FastAPI + Python (Scokit-learn, RAG)"
    p = tf.add_paragraph()
    p.text = "• Database: PostgreSQL + pgvector (Scalable Data)"
    p = tf.add_paragraph()
    p.text = "• Infrastructure: Docker Compose"

    # --- Slide 10: Call to Action ---
    slide = add_slide(1, "Contact Us")
    tf = slide.placeholders[1].text_frame
    tf.text = '"Let\'s bank the unbanked — intelligently."'
    
    p = tf.add_paragraph()
    p.text = "📧 Contact: team@creditai.et"
    p.level = 1
    
    p = tf.add_paragraph()
    p.text = "🌐 Demo: http://localhost:5173"
    p.level = 1
    
    p = tf.add_paragraph()
    p.text = "Review the Code: GitHub Repository"
    p.level = 1

    # Save
    prs.save('/Users/imranabdul/Documents/GitHub/Kifiya/hackathon /Credit_Tier_AI_Presentation.pptx')
    print("Presentation created successfully: Credit_Tier_AI_Presentation.pptx")

if __name__ == "__main__":
    create_presentation()
    
