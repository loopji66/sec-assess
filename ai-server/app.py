from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from google import genai
import traceback
import os

app = FastAPI()

# 구글 공식 최신 SDK 클라이언트 생성
client = genai.Client(
    api_key=os.environ["GEMINI_API_KEY"]
)

class SummaryRequest(BaseModel):
    text: str

@app.post("/summary")
def summary(req: SummaryRequest):
    try:
        print(f"[수신 데이터] text: {req.text}") 
        
        response = client.models.generate_content(
            model='gemini-2.5-flash',
            contents=f"다음 일정을 간단히 요약해줘.\n\n내용:\n{req.text}"
        )
        
        return {"summary": response.text}
        
    except Exception as e:
        print("❌ FastAPI 내부 에러 발생!")
        traceback.print_exc() 
        raise HTTPException(status_code=500, detail=str(e))